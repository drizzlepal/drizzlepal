// 浏览器端业务 API 与 Route Handler 之间的 RPC 参数编解码工具。
//
// 普通参数走 JSON；含 File/Blob 参数时改走 multipart/form-data，文件以
// file_0、file_1... 字段传输，参数中的文件位置用占位对象标记，服务端按
// 占位还原 File 实例。undefined/Date 也通过占位对象保持语义。

const MARKER = "__drizzlepal_rpc__";

type RpcMarker = "undefined" | "date" | "file";

interface RpcPlaceholder {
  [MARKER]: RpcMarker;
  value?: string;
  index?: number;
  name?: string;
  type?: string;
}

function isFileLike(value: unknown): value is File {
  return typeof File !== "undefined" && value instanceof File;
}

function isBlobLike(value: unknown): value is Blob {
  return typeof Blob !== "undefined" && value instanceof Blob;
}

/** 跨 realm（如 jsdom 与 Node）下 `instanceof Date` 可能失真，用标记兜底。 */
function isDateLike(value: unknown): value is Date {
  return (
    value instanceof Date ||
    Object.prototype.toString.call(value) === "[object Date]"
  );
}

export interface SerializedRpcArgs {
  payload: unknown;
  files: File[];
}

/** 把 API 方法参数编码为可 JSON 序列化的载荷，并收集其中的 File 对象。 */
export function serializeRpcArgs(args: unknown[]): SerializedRpcArgs {
  const files: File[] = [];

  const encode = (value: unknown): unknown => {
    if (value === undefined) {
      return { [MARKER]: "undefined" } satisfies RpcPlaceholder;
    }
    if (isDateLike(value)) {
      return { [MARKER]: "date", value: value.toISOString() } satisfies RpcPlaceholder;
    }
    if (isFileLike(value)) {
      const index = files.length;
      files.push(value);
      return {
        [MARKER]: "file",
        index,
        name: value.name,
        type: value.type,
      } satisfies RpcPlaceholder;
    }
    if (isBlobLike(value)) {
      const file = new File([value], "blob", { type: value.type });
      const index = files.length;
      files.push(file);
      return {
        [MARKER]: "file",
        index,
        name: file.name,
        type: file.type,
      } satisfies RpcPlaceholder;
    }
    if (Array.isArray(value)) {
      return value.map(encode);
    }
    if (value && typeof value === "object") {
      const result: Record<string, unknown> = {};
      for (const [key, entry] of Object.entries(value)) {
        result[key] = encode(entry);
      }
      return result;
    }
    return value;
  };

  return { payload: encode(args), files };
}

/** 把路由层解析出的参数载荷还原为原始参数数组。 */
export function deserializeRpcArgs(payload: unknown, files: File[]): unknown[] {
  const decode = (value: unknown): unknown => {
    if (Array.isArray(value)) {
      return value.map(decode);
    }
    if (value && typeof value === "object") {
      const record = value as Record<string, unknown>;
      const marker = record[MARKER] as RpcMarker | undefined;
      if (marker === "undefined") {
        return undefined;
      }
      if (marker === "date" && typeof record.value === "string") {
        return new Date(record.value);
      }
      if (marker === "file" && typeof record.index === "number") {
        const file = files[record.index];
        if (!file) {
          throw new Error("缺少上传文件");
        }
        return file;
      }
      const result: Record<string, unknown> = {};
      for (const [key, entry] of Object.entries(record)) {
        result[key] = decode(entry);
      }
      return result;
    }
    return value;
  };

  const decoded = decode(payload);
  if (!Array.isArray(decoded)) {
    throw new Error("无效的请求参数");
  }
  return decoded;
}

export interface RpcRequestPayload {
  body: BodyInit;
  contentType: string | null;
}

/** 浏览器端构造发往 /api/bff/[scope]/[method] 的请求体。 */
export function buildRpcRequest(args: unknown[]): RpcRequestPayload {
  const { payload, files } = serializeRpcArgs(args);
  const encoded = JSON.stringify({ args: payload });

  if (files.length === 0) {
    return { body: encoded, contentType: "application/json" };
  }

  const form = new FormData();
  form.append("payload", encoded);
  files.forEach((file, index) => {
    form.append(`file_${index}`, file, file.name || "blob");
  });
  return { body: form, contentType: null };
}

/** 服务端 Route Handler 解析 /api/bff/[scope]/[method] 的请求体。 */
export async function parseRpcRequest(request: Request): Promise<unknown[]> {
  const contentType = request.headers.get("content-type") ?? "";

  if (contentType.toLowerCase().includes("multipart/form-data")) {
    const form = await request.formData();
    const rawPayload = form.get("payload");
    if (typeof rawPayload !== "string") {
      throw new Error("无效的请求参数");
    }
    const parsed = JSON.parse(rawPayload) as { args?: unknown };
    const files: File[] = [];
    for (let index = 0; ; index += 1) {
      const entry = form.get(`file_${index}`);
      if (entry === null) break;
      if (typeof entry === "string") {
        throw new Error("无效的上传文件");
      }
      files.push(entry);
    }
    return deserializeRpcArgs(parsed.args, files);
  }

  const parsed = (await request.json()) as { args?: unknown };
  return deserializeRpcArgs(parsed?.args, []);
}
