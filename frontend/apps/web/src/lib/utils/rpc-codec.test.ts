import { describe, expect, it } from "vitest";

import {
  buildRpcRequest,
  deserializeRpcArgs,
  parseRpcRequest,
  serializeRpcArgs,
} from "@/lib/utils/rpc-codec";

/** 构造一个只需满足 parseRpcRequest 读取 headers/formData 的请求对象。 */
function fakeMultipartRequest(form: FormData): Request {
  return {
    headers: new Headers({ "Content-Type": "multipart/form-data; boundary=test" }),
    formData: async () => form,
  } as unknown as Request;
}

describe("api-rpc", () => {
  it("preserves undefined, Date and nested objects", () => {
    const date = new Date("2026-12-31T00:00:00.000Z");
    const { payload, files } = serializeRpcArgs([
      { query: { keyword: "hello", cursor: undefined } },
      date,
    ]);
    const decoded = deserializeRpcArgs(payload, files) as [
      { query: { keyword: string; cursor: undefined } },
      Date,
    ];

    expect(files).toHaveLength(0);
    expect(decoded[0].query.keyword).toBe("hello");
    expect(decoded[0].query.cursor).toBeUndefined();
    expect(decoded[1]).toBeInstanceOf(Date);
    expect(decoded[1].toISOString()).toBe(date.toISOString());
  });

  it("encodes File arguments into multipart FormData", async () => {
    const file = new File(["hello"], "hello.txt", { type: "text/plain" });
    const requestPayload = buildRpcRequest(["content-1", file]);

    expect(requestPayload.contentType).toBeNull();
    expect(requestPayload.body).toBeInstanceOf(FormData);
    const form = requestPayload.body as FormData;
    expect(form.get("payload")).toBe(
      JSON.stringify({
        args: [
          "content-1",
          { __drizzlepal_rpc__: "file", index: 0, name: "hello.txt", type: "text/plain" },
        ],
      }),
    );
    expect((form.get("file_0") as File).name).toBe("hello.txt");

    const args = (await parseRpcRequest(fakeMultipartRequest(form))) as [string, File];
    expect(args[0]).toBe("content-1");
    expect(args[1]).toBeInstanceOf(File);
    expect(args[1].name).toBe("hello.txt");
    await expect(args[1].text()).resolves.toBe("hello");
  });

  it("parses JSON request payloads", async () => {
    const requestPayload = buildRpcRequest([{ page: 1 }, "abc"]);
    expect(requestPayload.contentType).toBe("application/json");
    const request = new Request("http://localhost/api/bff/tag/fetchTags", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: requestPayload.body,
    });
    await expect(parseRpcRequest(request)).resolves.toEqual([{ page: 1 }, "abc"]);
  });

  it("rejects invalid payloads", () => {
    expect(() => deserializeRpcArgs({ not: "array" }, [])).toThrow("无效的请求参数");
  });
});
