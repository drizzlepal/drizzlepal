# 文件分片上传实战：TypeScript 并发断点续传与 Spring Boot 实现

> 归档自 `drizzlepal-tech-blog` | 标签：文件上传、TypeScript、Spring Boot、断点续传

大文件上传在弱网、刷新页面或代理超时时容易失败。本文用 TypeScript 在浏览器实现切片、并发队列、进度条与断点续传，用 Spring Boot 实现会话、分片校验、加锁合并和幂等 `complete`，并补充哈希、参数、安全、对象存储直传与排障细节。

## 一、从一次 POST 到分片协议

先看一次 `POST /upload` 上传 1 GB 文件会发生什么。浏览器把整个文件塞进一个 `multipart/form-data` 请求，请求耗时可能几分钟，期间任何一次 TCP 断开、网关超时或页面刷新都会让这次上传全部作废，重试只能从头再来。网关和 Spring 的请求体上限也通常按小文件配置，调大后又会让单个请求长期占用连接和临时磁盘。

分片上传把文件按固定大小切成若干块，每块单独发送。这样一个分片失败只需要重传当前分片，浏览器可以并发上传几个分片，进度条能按已完成字节平滑前进，刷新页面后还能向服务端询问哪些分片已经到达。文件在服务端合并之前仍然只是一堆临时分片，最终正确性仍由服务端的完整性校验保证。

![切片上传协议：初始化、断点查询、并发传片、服务端合并](assets/upload-01-protocol-flow.drawio.svg)

协议保持五个接口就够了，接口设计要围绕“会话”和“幂等”两个词：

| 方法与路径 | 作用 | 幂等性 |
|-------------|------|--------|
| `POST /api/uploads/init` | 创建或复用上传会话，返回 `uploadId`、`chunkSize`、`totalChunks`、`uploadedChunks` | 同一用户同一文件指纹可复用进行中的会话 |
| `GET /api/uploads/{uploadId}` | 查询会话状态和服务端已确认的分片下标 | 只读 |
| `PUT /api/uploads/{uploadId}/chunks/{index}` | 上传一个分片的二进制内容 | 同一分片可重复上传，成功后覆盖已有分片 |
| `POST /api/uploads/{uploadId}/complete` | 校验分片、合并文件并返回 `fileId` | 已完成时重复调用返回同一个 `fileId` |
| `DELETE /api/uploads/{uploadId}` | 取消上传并清理临时分片 | 重复取消视为成功 |

初始化请求由浏览器提交文件大小、整文件 SHA-256、分片大小和分片数量，服务端仍然会自己计算一次 `totalChunks` 并与客户端提交值比对，避免客户端传入越界或互相矛盾的数字。服务端返回的 `uploadedChunks` 是断点续传的依据，客户端不要只依赖浏览器本地记录。

```json
{
  "uploadId": "0b8e5c5e-8f4e-4d2f-9d5e-2a1b3c4d5e6f",
  "chunkSize": 5242880,
  "totalChunks": 20,
  "uploadedChunks": [0, 1, 2],
  "status": "UPLOADING"
}
```

## 二、浏览器端：并发队列与进度条

文件在浏览器里用 `file.slice(start, end)` 切分，得到的是指向原文件的 `Blob` 视图，不需要把整个文件复制到内存。每个分片的起始位置由 `index × chunkSize` 决定，最后一片大小是 `file.size - chunkSize × (totalChunks - 1)`。上传时通常使用 `XMLHttpRequest` 而不是 `fetch`，因为大多数浏览器没有提供 `fetch` 的文件上传进度，而 XHR 的 `xhr.upload.onprogress` 可以持续报告当前请求已经发送的字节数。若项目运行在较新的 Chromium 且确认支持 `fetch` 的请求流，也可以替换传输层，但队列和进度模型不变。

![并发队列与总进度：完成字节加上在途字节，失败重试不能重复累加](assets/upload-02-concurrency-progress.drawio.svg)

进度不能只在每个 `progress` 事件里简单相加，否则重试和并发会让数字失真。维护每个分片任务的状态 `pending / uploading / done / failed`：已完成分片贡献完整字节，上传中的分片贡献当前已发送字节，等待和失败的分片贡献 0；某个分片开始重试前先把它的在途字节清零，成功后再一次性把整片字节计入已完成。整体进度按下面的方式计算：

```text
进度 = (Σ 已完成分片大小 + Σ 上传中分片已发送字节) / 文件总大小
```

先定义类型、HTTP 错误和 JSON 请求辅助函数。`HttpError` 保留状态码，后面的重试策略会用到它：

```ts
export type UploadStatus = 'UPLOADING' | 'MERGING' | 'COMPLETED' | 'ABORTED';

export interface InitRequest {
  fileName: string;
  fileSize: number;
  fileHash: string;
  chunkSize: number;
  totalChunks: number;
}

export interface InitResponse {
  uploadId: string;
  chunkSize: number;
  totalChunks: number;
  uploadedChunks: number[];
  status?: UploadStatus;
  fileId?: string | null;
}

export class HttpError extends Error {
  constructor(readonly status: number, message: string) {
    super(message);
  }
}

export class NetworkError extends Error {}

async function api<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, {
    credentials: 'include',
    ...init,
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
  });
  if (!response.ok) {
    throw new HttpError(response.status, await response.text());
  }
  return (await response.json()) as T;
}
```

单个分片的传输函数用 XHR 封装，带上分片哈希请求头，支持 `AbortSignal` 取消和超时。这里把 `XMLHttpRequest` 的 `onerror`、`ontimeout` 转成可重试的 `NetworkError`，而 HTTP 状态码错误交给 `HttpError` 判断：

```ts
interface PutChunkOptions {
  uploadId: string;
  index: number;
  blob: Blob;
  chunkHash: string;
  signal: AbortSignal;
  timeoutMs?: number;
  onProgress: (loaded: number) => void;
}

async function sha256Hex(blob: Blob): Promise<string> {
  const buffer = await blob.arrayBuffer();
  const digest = await crypto.subtle.digest('SHA-256', buffer);
  return Array.from(new Uint8Array(digest))
    .map(byte => byte.toString(16).padStart(2, '0'))
    .join('');
}

function putChunk(options: PutChunkOptions): Promise<void> {
  return new Promise((resolve, reject) => {
    if (options.signal.aborted) {
      reject(new DOMException('aborted', 'AbortError'));
      return;
    }
    const xhr = new XMLHttpRequest();
    const onAbort = () => xhr.abort();
    const cleanup = () => options.signal.removeEventListener('abort', onAbort);
    options.signal.addEventListener('abort', onAbort, { once: true });

    xhr.open('PUT', `/api/uploads/${options.uploadId}/chunks/${options.index}`);
    xhr.timeout = options.timeoutMs ?? 120_000;
    xhr.setRequestHeader('Content-Type', 'application/octet-stream');
    xhr.setRequestHeader('X-Chunk-SHA256', options.chunkHash);
    xhr.upload.onprogress = event => {
      if (event.lengthComputable) options.onProgress(event.loaded);
    };
    xhr.onload = () => {
      cleanup();
      if (xhr.status >= 200 && xhr.status < 300) resolve();
      else reject(new HttpError(xhr.status, xhr.responseText || `HTTP ${xhr.status}`));
    };
    xhr.onerror = () => {
      cleanup();
      reject(new NetworkError('分片上传网络错误'));
    };
    xhr.ontimeout = () => {
      cleanup();
      reject(new NetworkError('分片上传超时'));
    };
    xhr.onabort = () => {
      cleanup();
      reject(new DOMException('aborted', 'AbortError'));
    };
    xhr.send(options.blob);
  });
}
```

下面这个 `ChunkUploader` 把缺失分片放进队列，启动固定数量的 worker 并发消费。分片成功才标记 `done`；网络错误、408、429、5xx 指数退避后重试；4xx 业务错误直接失败。进度回调做了 100 ms 节流，避免每个 `progress` 事件都触发 React 或 Vue 重新渲染。`completeUpload` 和文件哈希函数会在后面的章节补齐：

```ts
type TaskState = 'pending' | 'uploading' | 'done' | 'failed';

interface ChunkTask {
  index: number;
  blob: Blob;
  loaded: number;
  state: TaskState;
}

function sleep(ms: number, signal: AbortSignal): Promise<void> {
  return new Promise((resolve, reject) => {
    if (signal.aborted) {
      reject(new DOMException('aborted', 'AbortError'));
      return;
    }
    let timer: ReturnType<typeof setTimeout>;
    const onAbort = () => {
      clearTimeout(timer);
      reject(new DOMException('aborted', 'AbortError'));
    };
    timer = setTimeout(() => {
      signal.removeEventListener('abort', onAbort);
      resolve();
    }, ms);
    signal.addEventListener('abort', onAbort, { once: true });
  });
}

function isRetryable(error: unknown): boolean {
  if (error instanceof HttpError) {
    return error.status === 408 || error.status === 429 || error.status >= 500;
  }
  return error instanceof NetworkError;
}

export class ChunkUploader {
  private readonly tasks: ChunkTask[] = [];
  private readonly controllers = new Set<AbortController>();
  private aborted = false;
  private lastError: unknown = null;
  private lastProgressAt = 0;

  constructor(
    private readonly file: File,
    private readonly init: InitResponse,
    private readonly concurrency: number,
    private readonly onProgress: (ratio: number) => void,
  ) {
    const uploaded = new Set(init.uploadedChunks);
    for (let index = 0; index < init.totalChunks; index++) {
      const start = index * init.chunkSize;
      const end = Math.min(file.size, start + init.chunkSize);
      const blob = file.slice(start, end);
      const done = uploaded.has(index);
      this.tasks.push({
        index,
        blob,
        state: done ? 'done' : 'pending',
        loaded: done ? blob.size : 0,
      });
    }
    this.onProgress(this.getProgress());
  }

  private getProgress(): number {
    if (this.file.size === 0) return 1;
    const loaded = this.tasks.reduce((sum, task) => {
      if (task.state === 'done') return sum + task.blob.size;
      if (task.state === 'uploading') return sum + task.loaded;
      return sum;
    }, 0);
    return Math.min(1, loaded / this.file.size);
  }

  private emitProgress(force = false): void {
    const now = performance.now();
    if (!force && now - this.lastProgressAt < 100) return;
    this.lastProgressAt = now;
    this.onProgress(this.getProgress());
  }

  private async uploadWithRetry(task: ChunkTask, signal: AbortSignal): Promise<void> {
    const maxAttempts = 4;
    for (let attempt = 1; attempt <= maxAttempts; attempt++) {
      if (signal.aborted) throw new DOMException('aborted', 'AbortError');
      task.loaded = 0;
      this.emitProgress(true);
      try {
        const chunkHash = await sha256Hex(task.blob);
        await putChunk({
          uploadId: this.init.uploadId,
          index: task.index,
          blob: task.blob,
          chunkHash,
          signal,
          onProgress: loaded => {
            if (signal.aborted) return;
            task.loaded = Math.min(loaded, task.blob.size);
            this.emitProgress();
          },
        });
        return;
      } catch (error) {
        if (signal.aborted) throw error;
        if (attempt === maxAttempts || !isRetryable(error)) throw error;
        const backoff = Math.min(30_000, 500 * 2 ** (attempt - 1));
        await sleep(backoff + Math.random() * 300, signal);
      }
    }
  }

  private async worker(): Promise<void> {
    while (!this.aborted) {
      const task = this.tasks.find(item => item.state === 'pending');
      if (!task) return;
      task.state = 'uploading';
      task.loaded = 0;
      const controller = new AbortController();
      this.controllers.add(controller);
      try {
        await this.uploadWithRetry(task, controller.signal);
        task.state = 'done';
        task.loaded = task.blob.size;
        this.emitProgress(true);
      } catch (error) {
        if (this.aborted) {
          task.state = 'pending';
          task.loaded = 0;
        } else {
          task.state = 'failed';
          task.loaded = 0;
          this.lastError = error;
          this.emitProgress(true);
        }
      } finally {
        this.controllers.delete(controller);
      }
    }
  }

  async start(): Promise<string> {
    for (const task of this.tasks) {
      if (task.state === 'failed') {
        task.state = 'pending';
        task.loaded = 0;
      }
    }
    this.aborted = false;
    this.lastError = null;
    const workerCount = Math.min(this.concurrency, Math.max(1, this.tasks.length));
    await Promise.all(Array.from({ length: workerCount }, () => this.worker()));
    if (this.aborted) throw new DOMException('已暂停', 'AbortError');
    if (this.tasks.some(task => task.state === 'failed')) {
      throw this.lastError instanceof Error ? this.lastError : new Error('分片上传失败');
    }
    const { fileId } = await completeUpload(this.init.uploadId);
    this.emitProgress(true);
    return fileId;
  }

  pause(): void {
    this.aborted = true;
    for (const controller of this.controllers) controller.abort();
  }
}
```

暂停时调用 `uploader.pause()`，它会触发所有在途请求的 `AbortController`，并把被中断的分片重新标记为 `pending`；继续上传时再次调用 `start()`，已经 `done` 的分片不会重复发送。页面刷新后内存里的任务列表丢失，这时才需要下面的断点记录和服务端会话查询来恢复。

## 三、整体架构与职责边界

把浏览器和服务端放在一起看，整个流程可以分成四块职责：浏览器负责切片、计算指纹、调度并发、聚合进度和本地保存 `uploadId`；Spring Boot 负责鉴权、会话状态、分片校验写入和合并；会话存储保存 `uploadId` 对应的状态、归属与分片信息；临时分片存储和最终文件存储分别承载上传中的碎片与合并后的文件。

![整体架构：浏览器负责调度与进度，服务端负责校验、状态与合并](assets/upload-03-architecture.drawio.svg)

两条边界要提前说清楚。浏览器提交的进度、文件名、大小、分片哈希都属于客户端声明，服务端不能拿它们当事实，必须自己校验大小、归属和哈希；服务端也不能假设自己只有一台机器，会话状态、合并锁和临时分片要么放共享存储，要么放到 Redis、数据库和对象存储里，进程内缓存只适合单机示例。

在单机或中小规模系统里，把临时分片放在后端本地磁盘、会话放 Redis、最终文件放本地文件服务已经够用；当应用部署到多个副本时，临时分片必须落到共享卷或改用对象存储直传，否则 `uploadId` 的写分片请求被负载均衡到另一个节点时就会找不到分片文件。

## 四、断点续传与文件指纹

断点续传的核心是找到同一个文件对应的会话。浏览器先计算文件指纹，常见做法是文件大小、修改时间和内容 SHA-256 组合，本文直接用整文件 SHA-256 作为内容指纹，配合服务端的会话过期时间。计算哈希应该放在 Web Worker 里并分块读取文件，主线程只接收进度消息，否则大文件计算期间页面会卡住。

浏览器原生 `crypto.subtle.digest` 只能一次接收完整 `ArrayBuffer`，没有增量 `update` 接口，把几 GB 文件一次性读入内存并不现实。示例用 `hash-wasm` 的流式 SHA-256，每次只读取几 MB 送入 hasher，内存占用保持稳定；如果项目不想引入依赖，也可以在 Worker 里用支持增量计算的 WASM 哈希库，或者把文件指纹计算做成服务端辅助接口，但不要把整文件读进主线程内存。

![断点续传：同一文件指纹找回 uploadId，只补传服务端还没有的分片](assets/upload-04-resume-flow.drawio.svg)

Worker 文件只负责计算哈希和回报进度，错误也通过消息传回主线程，方便在界面上区分“哈希失败”和“网络失败”：

```ts
// hash.worker.ts
import { createSHA256 } from 'hash-wasm';

self.onmessage = async (event: MessageEvent<{ file: File; readSize: number }>) => {
  const { file, readSize } = event.data;
  try {
    const hasher = await createSHA256();
    hasher.init();
    for (let offset = 0; offset < file.size; offset += readSize) {
      const buffer = await file.slice(offset, offset + readSize).arrayBuffer();
      hasher.update(new Uint8Array(buffer));
      self.postMessage({
        type: 'progress',
        loaded: Math.min(offset + readSize, file.size),
        total: file.size,
      });
    }
    self.postMessage({ type: 'done', hash: hasher.digest('hex') });
  } catch (error) {
    const message = error instanceof Error ? error.message : String(error);
    self.postMessage({ type: 'error', message });
  }
};
```

主线程封装一个返回 `Promise` 的 `hashFile`，Bundler 使用 `new URL('./hash.worker.ts', import.meta.url)` 加载 Worker。若项目构建工具不支持这种写法，改用项目现有的 Worker 加载方式即可：

```ts
function hashFile(file: File, onProgress: (ratio: number) => void): Promise<string> {
  return new Promise((resolve, reject) => {
    const worker = new Worker(new URL('./hash.worker.ts', import.meta.url), { type: 'module' });
    const finish = () => worker.terminate();
    worker.onmessage = (event: MessageEvent) => {
      const message = event.data;
      if (message.type === 'progress') {
        onProgress(message.loaded / message.total);
      } else if (message.type === 'done') {
        finish();
        resolve(message.hash);
      } else if (message.type === 'error') {
        finish();
        reject(new Error(message.message));
      }
    };
    worker.onerror = event => {
      finish();
      reject(new Error(event.message || '文件哈希计算失败'));
    };
    worker.postMessage({ file, readSize: 2 * 1024 * 1024 });
  });
}
```

本地断点记录只需要保存 `uploadId` 和文件指纹，不要把文件内容写进 `localStorage`。键用文件哈希拼接，避免用户把同名但内容不同的文件重新选择时误用旧会话；记录本身不具授权能力，服务端仍然要根据登录用户校验归属：

```ts
interface ResumeRecord {
  uploadId: string;
  fileHash: string;
  savedAt: number;
}

function resumeKey(fileHash: string): string {
  return `upload:resume:${fileHash}`;
}

function saveResumeRecord(record: ResumeRecord): void {
  localStorage.setItem(resumeKey(record.fileHash), JSON.stringify(record));
}

function readResumeRecord(fileHash: string): ResumeRecord | null {
  const raw = localStorage.getItem(resumeKey(fileHash));
  if (!raw) return null;
  try {
    const record = JSON.parse(raw) as ResumeRecord;
    return record.fileHash === fileHash ? record : null;
  } catch {
    return null;
  }
}

type ResumeResult =
  | { status: 'COMPLETED'; fileId: string }
  | { status: 'UPLOADING' | 'MERGING'; init: InitResponse };

async function initOrResume(
  file: File,
  fileHash: string,
  chunkSize = 5 * 1024 * 1024,
): Promise<ResumeResult> {
  const saved = readResumeRecord(fileHash);
  if (saved) {
    try {
      const existing = await api<InitResponse>(`/api/uploads/${saved.uploadId}`);
      if (existing.status === 'COMPLETED' && existing.fileId) {
        return { status: 'COMPLETED', fileId: existing.fileId };
      }
      if (existing.status === 'UPLOADING' || existing.status === 'MERGING') {
        return { status: existing.status, init: existing };
      }
    } catch (error) {
      if (!(error instanceof HttpError) || error.status !== 404) throw error;
    }
  }
  const created = await api<InitResponse>('/api/uploads/init', {
    method: 'POST',
    body: JSON.stringify({
      fileName: file.name,
      fileSize: file.size,
      fileHash,
      chunkSize,
      totalChunks: Math.ceil(file.size / chunkSize),
    } satisfies InitRequest),
  });
  saveResumeRecord({ uploadId: created.uploadId, fileHash, savedAt: Date.now() });
  return { status: 'UPLOADING', init: created };
}
```

把哈希、初始化和上传器串起来，页面刷新后重新选择同一个文件，会得到同一文件哈希，先从本地记录拿 `uploadId` 查询服务端状态，再让 `ChunkUploader` 只把 `pending` 分片放进队列。若本地记录已被清理，服务端也可以按 `userId + fileHash` 索引复用仍在有效期内的会话，`init` 返回同样的 `uploadId` 和 `uploadedChunks`。

```ts
async function uploadFile(
  file: File,
  onHashProgress: (ratio: number) => void,
  onUploadProgress: (ratio: number) => void,
): Promise<string> {
  const fileHash = await hashFile(file, onHashProgress);
  const resumed = await initOrResume(file, fileHash);
  if (resumed.status === 'COMPLETED') return resumed.fileId;
  const uploader = new ChunkUploader(file, resumed.init, 3, onUploadProgress);
  // 把 uploader 交给页面组件保存，暂停按钮调用 uploader.pause()
  return uploader.start();
}
```

整文件 SHA-256 的代价是选择文件后要等一段时间，文件越大等待越久。另一种做法是用“首块 + 中间块 + 尾块 + 文件大小 + 最后修改时间”的抽样指纹快速定位会话，但抽样值只能作为会话查找键，最终合并阶段服务端仍要计算整文件哈希或对象存储校验和来保证完整性；如果客户端提交的 `fileHash` 只是抽样值，服务端就不能直接拿它和整文件 SHA-256 比较，需要分别保存“会话指纹”和“最终内容校验值”。

## 五、Spring Boot 服务端：分片写入与校验

服务端用原始二进制请求体接收分片，接口声明 `consumes = application/octet-stream`，通过 `HttpServletRequest.getInputStream()` 流式读取，不把整个请求体交给 `MultipartFile` 或一次性读成 `byte[]`。这样每个分片只占用固定大小的复制缓冲区，也避免了 multipart 解析器默认把文件落到临时目录。如果项目必须沿用表单上传，则需要把 `spring.servlet.multipart.max-file-size`、`max-request-size` 调到合适值，并同样流式写入自己的分片文件。

先定义会话模型、请求响应对象和控制器。示例里的 `@RequestAttribute("userId")` 表示由鉴权过滤器或拦截器注入的当前用户标识，实际项目替换成自己的认证方式即可；`UploadException` 携带 `HttpStatus`，由统一异常处理转成标准错误响应。

```java
public enum UploadStatus { UPLOADING, MERGING, COMPLETED, ABORTED }

public record UploadSession(
        String uploadId,
        String userId,
        String fileName,
        long fileSize,
        String fileHash,
        long chunkSize,
        int totalChunks,
        UploadStatus status,
        String fileId) {}

public record InitRequest(
        @NotBlank @Size(max = 255) String fileName,
        @Positive long fileSize,
        @NotBlank @Pattern(regexp = "[0-9a-f]{64}") String fileHash,
        @Positive long chunkSize,
        @Positive int totalChunks) {}

public record InitResponse(
        String uploadId,
        long chunkSize,
        int totalChunks,
        List<Integer> uploadedChunks,
        UploadStatus status) {}

public record UploadStatusResponse(
        String uploadId,
        UploadStatus status,
        long chunkSize,
        int totalChunks,
        List<Integer> uploadedChunks,
        String fileId) {}

public record CompleteOutcome(UploadStatus status, String fileId) {}

@RestController
@RequestMapping("/api/uploads")
public class UploadController {
    private final UploadService service;

    public UploadController(UploadService service) {
        this.service = service;
    }

    @PostMapping("/init")
    public InitResponse init(@Valid @RequestBody InitRequest request,
                             @RequestAttribute("userId") String userId) throws IOException {
        return service.init(userId, request);
    }

    @GetMapping("/{uploadId}")
    public UploadStatusResponse get(@PathVariable String uploadId,
                                    @RequestAttribute("userId") String userId) {
        return service.get(uploadId, userId);
    }

    @PutMapping(path = "/{uploadId}/chunks/{index}",
                consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<Void> uploadChunk(
            @PathVariable String uploadId,
            @PathVariable int index,
            @RequestAttribute("userId") String userId,
            @RequestHeader(value = "X-Chunk-SHA256", required = false) String chunkHash,
            HttpServletRequest request) throws IOException {
        service.writeChunk(uploadId, index, userId,
                request.getContentLengthLong(), request.getInputStream(), chunkHash);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{uploadId}/complete")
    public ResponseEntity<CompleteOutcome> complete(
            @PathVariable String uploadId,
            @RequestAttribute("userId") String userId) throws IOException {
        CompleteOutcome outcome = service.complete(uploadId, userId);
        return outcome.status() == UploadStatus.MERGING
                ? ResponseEntity.accepted().body(outcome)
                : ResponseEntity.ok(outcome);
    }

    @DeleteMapping("/{uploadId}")
    public ResponseEntity<Void> abort(@PathVariable String uploadId,
                                      @RequestAttribute("userId") String userId) throws IOException {
        service.abort(uploadId, userId);
        return ResponseEntity.noContent().build();
    }
}
```

会话存储抽成接口，Redis 实现保存会话 JSON、文件指纹索引和分布式锁。锁用 `SET NX EX` 获取，释放时用 Lua 先比对 token 再删除，避免锁过期后误删其他节点的锁；如果项目已经使用数据库，也可以用带状态条件的 `UPDATE` 加唯一约束实现同样的状态迁移，不一定要引入 Redis。

```java
public interface UploadSessionStore {
    Optional<UploadSession> find(String uploadId);
    Optional<UploadSession> findActive(String userId, String fileHash);
    void save(UploadSession session, Duration ttl);
    boolean tryLock(String uploadId, String token, Duration ttl);
    void unlock(String uploadId, String token);
}

@Component
public class RedisUploadSessionStore implements UploadSessionStore {
    private static final DefaultRedisScript<Long> UNLOCK = new DefaultRedisScript<>(
            "if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redis;
    private final ObjectMapper json;

    public RedisUploadSessionStore(StringRedisTemplate redis, ObjectMapper json) {
        this.redis = redis;
        this.json = json;
    }

    private static String sessionKey(String uploadId) {
        return "upload:session:" + uploadId;
    }

    private static String indexKey(String userId, String fileHash) {
        return "upload:index:" + userId + ":" + fileHash;
    }

    private static String lockKey(String uploadId) {
        return "upload:lock:" + uploadId;
    }

    @Override
    public Optional<UploadSession> find(String uploadId) {
        String raw = redis.opsForValue().get(sessionKey(uploadId));
        if (raw == null) return Optional.empty();
        try {
            return Optional.of(json.readValue(raw, UploadSession.class));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("上传会话数据损坏", e);
        }
    }

    @Override
    public Optional<UploadSession> findActive(String userId, String fileHash) {
        String uploadId = redis.opsForValue().get(indexKey(userId, fileHash));
        if (uploadId == null) return Optional.empty();
        return find(uploadId).filter(s -> s.status() == UploadStatus.UPLOADING);
    }

    @Override
    public void save(UploadSession session, Duration ttl) {
        try {
            redis.opsForValue().set(sessionKey(session.uploadId()),
                    json.writeValueAsString(session), ttl);
            if (session.status() == UploadStatus.UPLOADING) {
                redis.opsForValue().set(indexKey(session.userId(), session.fileHash()),
                        session.uploadId(), ttl);
            }
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("上传会话序列化失败", e);
        }
    }

    @Override
    public boolean tryLock(String uploadId, String token, Duration ttl) {
        return Boolean.TRUE.equals(
                redis.opsForValue().setIfAbsent(lockKey(uploadId), token, ttl));
    }

    @Override
    public void unlock(String uploadId, String token) {
        redis.execute(UNLOCK, List.of(lockKey(uploadId)), token);
    }
}
```

服务层的初始化会校验文件大小、分片大小、最大分片数和 `totalChunks`，并限制用户不能无限创建会话。`writeChunk` 是服务端最需要仔细处理的入口：先确认会话归属和状态，再校验分片下标、期望大小，流式写入临时文件并同时计算 SHA-256，最后原子改名成 `.part` 文件。写入过程中超过期望大小立刻中止，不能信任 `Content-Length`；即使客户端使用 chunked 传输没有长度头，服务端也要按实际读取字节数限制。

```java
@Service
public class UploadService {
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024 * 1024;
    private static final long MIN_CHUNK_SIZE = 1L * 1024 * 1024;
    private static final long MAX_CHUNK_SIZE = 16L * 1024 * 1024;
    private static final int MAX_CHUNKS = 10_000;
    private static final Duration SESSION_TTL = Duration.ofHours(24);
    private static final Pattern UPLOAD_ID = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    private final UploadSessionStore store;
    private final Path root;

    public UploadService(UploadSessionStore store,
                         @Value("${app.upload.dir:/var/lib/app/uploads}") String dir) {
        this.store = store;
        this.root = Paths.get(dir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public InitResponse init(String userId, InitRequest request) throws IOException {
        if (request.fileSize() > MAX_FILE_SIZE) throw badRequest("文件超过大小上限");
        if (request.chunkSize() < MIN_CHUNK_SIZE || request.chunkSize() > MAX_CHUNK_SIZE) {
            throw badRequest("chunkSize 超出允许范围");
        }
        long total = (request.fileSize() + request.chunkSize() - 1) / request.chunkSize();
        if (total > MAX_CHUNKS || total != request.totalChunks()) {
            throw badRequest("totalChunks 不匹配");
        }
        Optional<UploadSession> active = store.findActive(userId, request.fileHash());
        if (active.isPresent()) return toInitResponse(active.get());

        String uploadId = UUID.randomUUID().toString();
        UploadSession session = new UploadSession(
                uploadId, userId, request.fileName(), request.fileSize(),
                request.fileHash().toLowerCase(Locale.ROOT), request.chunkSize(),
                request.totalChunks(), UploadStatus.UPLOADING, null);
        Files.createDirectories(chunkDir(uploadId));
        store.save(session, SESSION_TTL);
        return toInitResponse(session);
    }

    public UploadStatusResponse get(String uploadId, String userId) {
        UploadSession session = requireOwned(uploadId, userId);
        return new UploadStatusResponse(
                session.uploadId(), session.status(), session.chunkSize(),
                session.totalChunks(), listUploadedChunks(session), session.fileId());
    }

    public void writeChunk(String uploadId, int index, String userId, long contentLength,
                           InputStream body, String chunkHash) throws IOException {
        UploadSession session = requireOwned(uploadId, userId);
        if (session.status() != UploadStatus.UPLOADING) {
            throw new UploadException(HttpStatus.CONFLICT, "当前状态不允许写入分片");
        }
        if (index < 0 || index >= session.totalChunks()) throw badRequest("分片下标越界");
        long expected = expectedChunkSize(session, index);
        if (contentLength >= 0 && contentLength != expected) throw badRequest("分片大小不正确");

        Path dir = chunkDir(session.uploadId());
        Files.createDirectories(dir);
        Path tmp = dir.resolve(index + "." + UUID.randomUUID() + ".tmp");
        Path target = dir.resolve(index + ".part");
        MessageDigest digest = sha256();
        long written = 0;
        try (InputStream in = body) {
            try (OutputStream out = Files.newOutputStream(tmp, StandardOpenOption.CREATE_NEW)) {
                byte[] buffer = new byte[64 * 1024];
                int n;
                while ((n = in.read(buffer)) != -1) {
                    written += n;
                    if (written > expected) {
                        throw new UploadException(HttpStatus.PAYLOAD_TOO_LARGE, "分片超过允许大小");
                    }
                    out.write(buffer, 0, n);
                    digest.update(buffer, 0, n);
                }
            }
            if (written != expected) throw badRequest("分片大小不正确");
            if (chunkHash != null && !chunkHash.equalsIgnoreCase(hex(digest.digest()))) {
                throw badRequest("分片哈希不一致");
            }
            moveAtomically(tmp, target);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(tmp);
            throw e;
        }
    }

    private InitResponse toInitResponse(UploadSession session) {
        return new InitResponse(session.uploadId(), session.chunkSize(),
                session.totalChunks(), listUploadedChunks(session), session.status());
    }

    private List<Integer> listUploadedChunks(UploadSession session) {
        Path dir = chunkDir(session.uploadId());
        if (!Files.isDirectory(dir)) return List.of();
        List<Integer> result = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            files.forEach(path -> {
                String name = path.getFileName().toString();
                if (!name.endsWith(".part")) return;
                int index;
                try {
                    index = Integer.parseInt(name.substring(0, name.length() - 5));
                } catch (NumberFormatException e) {
                    return;
                }
                if (index < 0 || index >= session.totalChunks()) return;
                try {
                    if (Files.size(path) == expectedChunkSize(session, index)) result.add(index);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Collections.sort(result);
        return result;
    }

    private static long expectedChunkSize(UploadSession session, int index) {
        return index == session.totalChunks() - 1
                ? session.fileSize() - (long) session.chunkSize() * index
                : session.chunkSize();
    }

    private UploadSession requireOwned(String rawUploadId, String userId) {
        if (rawUploadId == null || !UPLOAD_ID.matcher(rawUploadId).matches()) {
            throw new UploadException(HttpStatus.NOT_FOUND, "上传会话不存在");
        }
        UploadSession session = store.find(rawUploadId)
                .orElseThrow(() -> new UploadException(HttpStatus.NOT_FOUND, "上传会话不存在"));
        if (!session.userId().equals(userId)) {
            throw new UploadException(HttpStatus.FORBIDDEN, "无权访问该上传会话");
        }
        return session;
    }

    private Path chunkDir(String uploadId) {
        return root.resolve("chunks").resolve(uploadId);
    }

    private Path finalDir() {
        return root.resolve("final");
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) builder.append(String.format("%02x", value));
        return builder.toString();
    }

    private static void moveAtomically(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static UploadException badRequest(String message) {
        return new UploadException(HttpStatus.BAD_REQUEST, message);
    }
}
```

这里把分片文件是否存在、大小是否正确作为“已经上传”的事实来源，Redis 里只保存会话状态，不单独维护一份容易和磁盘不一致的已上传下标集合。`moveAtomically` 保证进程崩溃时最多留下 `.tmp` 临时文件，不会出现一半内容却已经叫 `.part` 的情况；清理任务按修改时间删除超时的 `.tmp` 和过期会话目录即可。已经上传的分片重复 `PUT` 会重新写临时文件并替换 `.part`，因此客户端重试同一个分片是幂等的。

![服务端写分片：先写临时文件再原子改名，坏分片不能登记为成功](assets/upload-05-server-chunk-write.drawio.svg)

代理和框架的请求体限制要和分片大小一起配置。Nginx 的 `client_max_body_size` 至少要大于等于分片大小和请求头开销，上传接口建议设置 `proxy_request_buffering off` 让分片流式到达后端，并适当增大 `proxy_read_timeout`、`proxy_send_timeout`；Spring Boot 如果使用 `MultipartFile`，`spring.servlet.multipart.max-file-size` 默认是 1 MB、`max-request-size` 默认是 10 MB，需要按分片大小调整。原始二进制接口不经过 multipart 解析器，但也必须在代码里限制读取上限，不能让恶意请求无限写入磁盘。

## 六、complete 合并、幂等与分布式锁

所有分片上传完成后，浏览器调用 `complete`。这个接口不能简单地按顺序把文件拼起来：多个重试请求或两个应用节点可能同时到达，重复合并会浪费大量磁盘 IO，还可能互相覆盖最终文件。服务端用状态机把上传会话从 `UPLOADING` 推到 `MERGING`，再推到 `COMPLETED`，合并期间用分布式锁保证同一时刻只有一个执行者。

![complete 合并：状态机保证只合并一次，锁防止多节点同时合并](assets/upload-06-complete-state-machine.drawio.svg)

`complete` 的处理顺序是：先检查是否已经完成，已完成直接返回旧 `fileId`；尝试获取锁，拿不到锁说明其他请求正在合并，返回 202 让客户端稍后轮询；拿到锁后重新读取会话和校验全部分片存在且大小正确，再把状态改为 `MERGING`；按分片顺序流式写入临时文件，同时计算整文件 SHA-256，与初始化时提交的 `fileHash` 对比；一致后原子移动到最终存储，更新状态为 `COMPLETED` 并删除临时分片；任意一步失败都把状态恢复为 `UPLOADING`，保留分片以便重试。

```java
public CompleteOutcome complete(String uploadId, String userId) throws IOException {
    UploadSession initial = requireOwned(uploadId, userId);
    if (initial.status() == UploadStatus.COMPLETED) {
        return new CompleteOutcome(UploadStatus.COMPLETED, initial.fileId());
    }
    String token = UUID.randomUUID().toString();
    if (!store.tryLock(initial.uploadId(), token, Duration.ofMinutes(10))) {
        return new CompleteOutcome(UploadStatus.MERGING, null);
    }
    try {
        UploadSession session = requireOwned(uploadId, userId);
        if (session.status() == UploadStatus.COMPLETED) {
            return new CompleteOutcome(UploadStatus.COMPLETED, session.fileId());
        }
        if (session.status() == UploadStatus.ABORTED) {
            throw new UploadException(HttpStatus.CONFLICT, "上传已取消");
        }
        for (int index = 0; index < session.totalChunks(); index++) {
            Path part = chunkDir(session.uploadId()).resolve(index + ".part");
            if (!Files.isRegularFile(part)
                    || Files.size(part) != expectedChunkSize(session, index)) {
                throw new UploadException(HttpStatus.CONFLICT, "分片不完整: " + index);
            }
        }
        store.save(changeStatus(session, UploadStatus.MERGING), Duration.ofHours(24));
        String fileId = UUID.randomUUID().toString();
        Files.createDirectories(finalDir());
        Path tmp = finalDir().resolve(fileId + ".tmp");
        Path finalPath = finalDir().resolve(fileId);
        MessageDigest digest = sha256();
        try {
            mergeChunks(session, tmp, digest);
            if (!hex(digest.digest()).equalsIgnoreCase(session.fileHash())) {
                throw new UploadException(HttpStatus.UNPROCESSABLE_ENTITY, "整文件哈希不一致");
            }
            moveAtomically(tmp, finalPath);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(tmp);
            store.save(changeStatus(session, UploadStatus.UPLOADING), Duration.ofHours(24));
            throw e;
        }
        store.save(changeStatus(session, UploadStatus.COMPLETED, fileId), Duration.ofDays(7));
        deleteChunksQuietly(session.uploadId());
        return new CompleteOutcome(UploadStatus.COMPLETED, fileId);
    } finally {
        store.unlock(initial.uploadId(), token);
    }
}

private void mergeChunks(UploadSession session, Path target, MessageDigest digest)
        throws IOException {
    try (FileChannel out = FileChannel.open(target,
            StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE)) {
        byte[] buffer = new byte[64 * 1024];
        for (int index = 0; index < session.totalChunks(); index++) {
            Path part = chunkDir(session.uploadId()).resolve(index + ".part");
            try (InputStream in = Files.newInputStream(part)) {
                int n;
                while ((n = in.read(buffer)) != -1) {
                    digest.update(buffer, 0, n);
                    ByteBuffer slice = ByteBuffer.wrap(buffer, 0, n);
                    while (slice.hasRemaining()) out.write(slice);
                }
            }
        }
        out.force(false);
    }
}

private static UploadSession changeStatus(UploadSession session, UploadStatus status) {
    return changeStatus(session, status, session.fileId());
}

private static UploadSession changeStatus(UploadSession session, UploadStatus status,
                                          String fileId) {
    return new UploadSession(session.uploadId(), session.userId(), session.fileName(),
            session.fileSize(), session.fileHash(), session.chunkSize(),
            session.totalChunks(), status, fileId);
}

public void abort(String uploadId, String userId) throws IOException {
    UploadSession session = requireOwned(uploadId, userId);
    if (session.status() == UploadStatus.COMPLETED) {
        throw new UploadException(HttpStatus.CONFLICT, "已完成的文件不能取消");
    }
    store.save(changeStatus(session, UploadStatus.ABORTED), Duration.ofMinutes(10));
    deleteChunksQuietly(session.uploadId());
}

private void deleteChunksQuietly(String uploadId) {
    Path dir = chunkDir(uploadId);
    if (!Files.isDirectory(dir)) return;
    try (Stream<Path> files = Files.list(dir)) {
        files.forEach(path -> {
            try {
                Files.deleteIfExists(path);
            } catch (IOException e) {
                // 记录日志，交给清理任务重试
            }
        });
    } catch (IOException e) {
        // 记录日志，交给清理任务重试
    }
}
```

`UploadException` 是一个携带 `HttpStatus` 的运行时异常，由 `@RestControllerAdvice` 统一转成 JSON 错误响应；清理任务负责删除已经不存在会话的空目录，以及超过保留时间仍未完成的 `.tmp` 分片。`abort` 只删除会话目录里的临时分片，不会触碰最终文件存储。

锁的租约时间要按最坏合并耗时估算，代码里的 10 分钟只是示例。文件特别大时合并可能超过租约，生产环境可以给锁加续租 watchdog，或者把大文件合并拆成后台任务并在合并循环里定期延长锁过期时间。还需注意，如果某次合并已经写好最终文件但进程在更新会话状态前崩溃，下一次 `complete` 会因为会话仍是 `MERGING` 而重新合并并生成新的 `fileId`，旧的最终文件需要靠清理任务按引用关系回收；如果对文件 ID 有更强的一致性要求，可以在最终文件移动前先写入文件记录，并用数据库事务保存 `fileId` 和会话状态。

前端收到 202 表示服务端正在合并，继续每秒轮询 `complete` 即可，重复调用是幂等的。下面的轮询函数在 30 次内拿不到结果就提示稍后重试，不会把“合并中”误判成失败：

```ts
async function completeUpload(uploadId: string): Promise<{ fileId: string }> {
  for (let attempt = 0; attempt < 30; attempt++) {
    const result = await api<{ status: string; fileId?: string }>(
      `/api/uploads/${uploadId}/complete`,
      { method: 'POST' },
    );
    if (result.status === 'COMPLETED' && result.fileId) {
      return { fileId: result.fileId };
    }
    await new Promise(resolve => setTimeout(resolve, 1000));
  }
  throw new Error('服务端仍在合并，请稍后重试');
}
```

还有一个小细节：浏览器可以在最后一片上传成功后把进度显示为“正在合并”，等 `complete` 返回后再置为 100%。完全按字节算进度时，所有分片发送完就达到 100%，但服务端还没完成合并和校验，界面上单独展示合并状态能避免用户以为卡住。

## 七、参数、重试与超时怎么定

分片大小和并发度没有一组放之四海而皆准的数字，需要结合文件规模、网络条件和后端承载能力决定。

![参数取舍：分片大小与并发度没有统一最优值](assets/upload-07-parameter-tradeoff.drawio.svg)

分片大小影响请求数量和失败重传成本。1 MB 分片在弱网下重传损失小，但请求数多，鉴权、哈希、连接和 Redis 查询的开销都会放大；5 MB 是常见的起步值，请求数量和单次重传成本比较均衡；10 MB 到 20 MB 能减少请求数，但失败一次要重传更多数据，单分片上传耗时更长，对浏览器内存、代理缓冲和服务端磁盘峰值要求更高。如果走对象存储直传，S3 兼容的 Multipart Upload 通常要求除最后一片外每个 part 不小于 5 MiB，且最多 10,000 个 part，具体以目标存储文档为准；如果是自建后端接收，5 MB 或 8 MB 都可以作为压测起点。

并发度决定吞吐上限，也决定浏览器和服务器承受的压力。HTTP/1.1 下浏览器对同一域名通常只有约 6 个连接，上传请求还会和页面接口、静态资源共享这些连接，所以 3 到 4 路并发是常见起点；启用 HTTP/2 后多路复用能减少连接数限制，但服务端磁盘、带宽、合并 CPU 和网关限流会先成为瓶颈。并发度不是越大越好，压测时观察失败率、超时率和后端磁盘 IO，再考虑根据成功率动态降低并发。

超时和重试只作用于可恢复错误。每个分片请求的超时时间应该大于弱网下单分片完成上传的最长耗时，同时不能长到让用户长时间卡在错误状态；网络错误、408、429、5xx 和超时可以做指数退避加随机抖动，最多重试 3 到 4 次，4xx 的大小不符、哈希不一致、越权访问直接失败。退避时间从几百毫秒开始逐次翻倍并设置上限，避免服务端恢复时大量客户端同一秒重试造成雪崩。

哈希计算同样是一项成本。整文件 SHA-256 在 Worker 里分块读取，不会卡住主线程，但几 GB 文件仍需要等待一段时间；上传阶段每个分片再计算一次 SHA-256 用于分片校验，通常和当前分片上传并行执行，不额外占用主线程太久。如果文件规模很大，可以在选择文件后先展示“计算文件校验中”的进度，再开始上传；也可以把分片哈希与整文件哈希合并到同一个 Worker 流程里缓存结果，减少重复读取。

## 八、安全边界与上线配置

分片上传把一次请求拆成多次，也把可攻击面拆成了多个字段。文件名、分片下标、`Content-Length`、分片哈希、`fileHash`、MIME 类型以及上传会话的 `uploadId` 都来自客户端，每一个都要在服务端重新校验。

![安全与可靠性边界：客户端传来的每个字段都要按不可信输入处理](assets/upload-08-security-boundary.drawio.svg)

路径穿越是最容易犯的错误。磁盘路径只用服务端生成的 `uploadId` 和整数分片下标拼接，原始文件名只作为展示字段和下载时的建议名称保存，不能参与临时目录或最终文件名；`uploadId` 必须是服务端生成的随机 UUID，进入路径前用正则验证格式。会话要绑定当前登录用户，查询分片、写分片、合并和取消都要检查归属，不能只凭知道 `uploadId` 就允许操作。

大小和状态校验要贯穿整个生命周期。初始化时限制单文件大小、分片大小范围、分片数量上限和单用户配额，`totalChunks` 由服务端根据文件大小和分片大小重新计算；写分片时检查会话状态、下标范围和实际读取字节数，不能只信 `Content-Length`；合并前确认全部分片存在且大小正确；合并后校验整文件哈希，再根据 magic bytes 和允许的文件类型白名单检查内容，不要只信任扩展名和 `Content-Type`。允许用户下载或转存之前，高风险业务还应接入病毒扫描，扫描未通过的文件隔离而不是直接提供给其他人下载。

上传接口还需要限流和鉴权。按用户或 IP 限制并发上传会话数和单位时间请求数，防止恶意创建大量会话或反复上传大分片占满磁盘；使用 Cookie 认证时注意 CSRF 防护和 `SameSite` 设置，使用 Token 时把令牌放在 `Authorization` 头并避免写进日志；跨域场景只允许可信源，不要用通配的 `Access-Control-Allow-Origin` 配合凭证上传。临时分片目录和最终文件目录分开，临时目录不对外暴露静态访问，清理任务定期删除过期会话目录、超时的 `.tmp` 和无人引用的孤儿文件。

如果使用对象存储预签名 URL 直传，签名有效期要尽量短并绑定目标 key、HTTP 方法和必要的请求头，上传完成后由后端校验 part 列表再调用 `CompleteMultipartUpload`；需要注意对象存储的 CORS 规则允许上传方法和请求头，同时防止签名 URL 被转发给未授权用户。无论采用哪种部署方式，代理层、Spring Boot、对象存储三处的请求体上限和超时配置都要彼此对齐，否则会出现本地正常、线上 413 或 504 的情况。

## 九、部署形态：应用收分片与对象存储直传

单机或小规模部署可以让 Spring Boot 直接接收分片，临时分片写本地磁盘，合并后把最终文件放到本地文件目录或再上传到对象存储。这种方案实现简单，前端只需要和业务后端打交道，缺点是应用服务器要承担上传带宽和磁盘空间，扩容到多实例时临时分片目录必须使用共享卷，或者让同一会话的请求固定到同一节点，但 `complete` 和重试请求仍可能被路由到其他节点，固定会话并不能彻底解决问题。

![部署形态：应用收分片，还是预签名 URL 直传对象存储](assets/upload-09-deployment-options.drawio.svg)

多节点和大文件场景更适合浏览器直传对象存储。后端 `init` 创建会话并返回每个分片的预签名 URL，或者返回一个 Multipart Upload 的 `uploadId` 和预签名 part 上传地址；浏览器并发把分片直接 `PUT` 到对象存储，记录每个 part 的编号和 ETag；全部分片完成后，浏览器把 part 列表交给后端，后端调用 `CompleteMultipartUpload` 合并对象，再更新会话状态并保存文件记录。这样应用服务器只处理元数据，不转发大文件字节，扩容也更简单。

对象存储直传要处理三件事。第一是 CORS，对象存储桶需要允许业务域名的 `PUT` 请求和必要的请求头，否则浏览器会拦截预检；第二是失败清理，未完成的 Multipart Upload 会持续占用存储，需要配置对象存储生命周期规则自动中止超过一定时间未完成的 multipart 上传，后端取消会话时也要主动调用 abort；第三是完整性校验，对象存储的 ETag 和分片校验和不一定等于整文件 SHA-256，S3 兼容服务有各自的 checksum 选项，后端需要按实际存储能力选择合适的校验方式，必要时在合并后异步下载校验或使用存储侧校验和。

临时分片放在共享卷时，`complete` 的锁和状态必须放在共享的 Redis 或数据库里，不能放在单机内存；最终文件如果还要进入另一个存储系统，就先把合并后的临时文件上传到对象存储再删除临时文件，或者直接把临时文件和最终存储放在同一文件系统上用原子改名。清理任务要能安全重复执行，判断依据是会话过期时间和临时文件修改时间，避免把其他节点正在合并的分片删掉。

## 十、故障排查与常见问题

分片上传的问题大多集中在三个位置：浏览器队列和进度状态、服务端会话与合并状态、代理和平台配置。排查时先看 Network 面板里失败请求的状态码和响应体，再查服务端日志中的 `uploadId`、分片下标和会话状态，最后核对代理与框架的上传上限。

![故障排查：先确认现象落在浏览器、服务端状态机还是代理配置](assets/upload-10-troubleshooting.drawio.svg)

### 10.1 刷新后进度回到 0，断点续传没有生效

场景：用户上传到一半刷新页面，重新选择同一个文件后从第一片重新开始。分析：常见原因是本地没有保存 `uploadId`，或者文件指纹重新计算后与保存时的值不同；另一种情况是服务端会话已过期、被清理，或者 `GET /api/uploads/{uploadId}` 因为跨节点找不到会话返回 404。解决思路：检查 `localStorage` 的键是否由同一个文件哈希生成，重新计算哈希期间文件是否被修改；确认 `initOrResume` 把服务端返回的 `uploadedChunks` 用于初始化任务状态，而不是只把 `uploadedChunks` 丢弃；会话过期后重新 `init` 是正常恢复路径，前端应平滑切换新 `uploadId`。

### 10.2 进度条超过 100%，或者重试时回退

场景：网络波动后进度条短暂超过 100%，或者某个分片重试时百分比下降。分析：超过 100% 通常是把失败分片之前上报过的 `loaded` 字节保留在累加里，重试成功后又把整片字节计了一次；进度回退是因为重试前把该分片的在途字节清零，这是为了保证最终数字准确，属于正常现象。解决思路：严格按 `done / uploading / pending / failed` 状态聚合进度，重试开始时清零当前分片在途字节，成功时只按整片大小计入一次，最后用 `Math.min(1, ratio)` 防护；如果产品上不希望百分比回退，可以在界面上同时显示“已确认分片数”或“重传中”状态，避免用户误以为上传倒退。

### 10.3 complete 一直返回 202 或 409

场景：分片都显示上传完成，但调用 `complete` 收到 202，或者偶尔收到 409。分析：202 表示其他请求正在合并，或者上一个执行者持有了锁；409 常见于分片缺失、分片大小不正确、会话已取消或被其他线程改成不可合并状态。解决思路：前端对 202 做有上限的轮询，不要立刻重新上传分片；服务端日志要打印会话状态、缺失分片下标和锁持有情况；检查合并锁的租约是否过短导致合并过程中被其他请求抢占，必要时增加续租；检查多实例是否连接了同一个 Redis 和同一套临时分片存储。

### 10.4 多实例部署后偶尔 404 或缺少分片

场景：本地单机测试正常，部署多个副本后 `complete` 报分片不完整，或者 `GET` 查询时有时找不到会话。分析：临时分片写在了某个副本的本地磁盘，下一次请求被负载均衡到另一个副本就看不到文件；会话或锁如果存在本机内存，也会出现同样的随机失败。解决思路：让所有副本共享临时分片存储，或者改用对象存储直传；会话状态、锁和已上传分片信息放 Redis 或数据库；临时分片和最终文件的原子移动要求在同一文件系统，跨节点共享 NFS 时还要确认原子改名语义；清理任务只清理已过期且确认无锁的会话。

### 10.5 能不能只用文件名或抽样哈希做续传键

场景：大文件计算完整 SHA-256 需要几秒钟，团队想直接用文件名加文件大小作为断点键。分析：文件名和大小相同不代表内容相同，用户修改文件内容后大小可能不变，继续使用旧会话会把新文件的分片写进旧会话，最终合并出的文件既不是旧文件也不是新文件。抽样哈希比完整哈希快很多，但碰撞概率更高，只适合作为会话查找线索。解决思路：断点键至少包含文件大小、最后修改时间和内容指纹，完整 SHA-256 是最直接可靠的选择；如果必须使用抽样指纹，只能用它查找会话，服务端仍要在合并时计算完整哈希或对象存储校验和并单独保存，不能把会话指纹和最终内容校验混为一谈。

### 10.6 秒传和删除已有文件怎么接入

场景：同一个文件被多个用户重复上传，或者上传完成后需要删除文件。分析：本文的核心流程已经保存了文件哈希和最终文件记录，可以在 `init` 阶段根据文件哈希查询已完成的文件记录实现秒传，但前提是服务端自己确认过该哈希对应的文件存在且完整，不能只凭客户端声称的哈希就直接返回成功。删除则涉及会话临时分片和最终文件，标准流程里取消会话只清理临时数据，删除最终文件需要额外的权限校验和引用计数。解决思路：秒传作为独立业务能力增加在 `init` 之前或 `init` 内部，记录文件哈希、大小、存储路径和引用关系；同一文件被多个业务引用时用引用计数或去重表管理，删除引用归零的最终文件；临时分片清理和最终文件删除分开做，避免用户取消上传时误删已被其他会话复用的文件。

### 10.7 使用 MultipartFile 还是原始二进制请求体

场景：项目习惯用 `MultipartFile` 接收上传，不确定分片接口是否应该继续使用表单。分析：`MultipartFile` 使用方便，但 Spring 默认限制较小，且 multipart 解析可能先落到临时目录再交给业务代码，分片数量多时多一层磁盘拷贝；原始二进制 `application/octet-stream` 请求体可以直接从输入流写分片并计算哈希，路径更短。解决思路：新项目优先使用原始二进制请求体加 `X-Chunk-SHA256` 请求头，配合 Nginx 和 Spring 的请求大小限制；已有系统必须用 multipart 时把 `max-file-size`、`max-request-size` 调到合适值，并在控制器里继续用流式读取和大小校验，不能因为用了 `MultipartFile` 就跳过服务端校验。

## 十一、小结与选型清单

把整篇文章的落地要点压缩成一张表：

| 场景 | 建议方案 | 关键提醒 |
|------|---------|---------|
| 内部系统，单文件几十到几百 MB | 分片 2～5 MB，并发 2～4，Spring Boot 接收并本地合并 | 调大代理和框架请求上限；会话和锁多实例共享 |
| 网盘、视频等 GB 级文件 | 分片 5～10 MB，并发 3～4，Worker 计算哈希，支持暂停和续传 | 完整 SHA-256 耗时与交互提示；临时分片容量监控 |
| 多副本部署或 Kubernetes | Redis/数据库存会话与锁，对象存储存分片或最终文件 | 不要依赖本地磁盘和内存缓存；清理任务幂等 |
| 浏览器直传对象存储 | 预签名 URL / Multipart Upload，分片不小于对象存储要求 | 配置 CORS、签名过期、中止未完成 multipart |
| 弱网和移动端 | 更小分片、更低并发、带抖动的退避重试 | 超时大于单分片最慢耗时；进度 UI 区分重试状态 |
| 对安全要求高的业务 | 服务端全量校验、magic bytes、病毒扫描、限流配额 | 不信任客户端文件名、类型和哈希声明 |

文件分片上传的协议本身不复杂，真正决定线上稳定性的是一致性和边界：文件指纹、服务端 `uploadedChunks`、分片原子写入、幂等 `complete`、分布式锁、安全校验和过期清理，每一项都要在代码和监控里有明确落点。把这些基础打牢之后，秒传、断点续传、并发队列和对象存储直传都是在同一套会话模型上增加能力，不需要重写上传链路。
