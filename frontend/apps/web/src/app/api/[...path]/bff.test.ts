import { beforeEach, describe, expect, it, vi } from "vitest";
import { NextRequest } from "next/server";

const { serverFetchMock } = vi.hoisted(() => ({
  serverFetchMock: vi.fn(),
}));

vi.mock("@/lib/server/http/fetch", () => ({
  serverFetch: serverFetchMock,
}));

import { ApiError } from "@workspace/commons/errors";

import { POST } from "@/app/api/[...path]/route";

const bffPost = (request: NextRequest) => POST(request);

function bffRequest(scope: string, method: string, body?: BodyInit, contentType?: string) {
  const headers: Record<string, string> = {};
  if (contentType) headers["Content-Type"] = contentType;
  return new NextRequest(`http://localhost/api/bff/${scope}/${method}`, {
    method: "POST",
    headers,
    body,
  });
}

function fakeMultipartRequest(form: FormData): NextRequest {
  return {
    url: "http://localhost/api/bff/content/uploadContentAttachment",
    method: "POST",
    headers: new Headers({ "Content-Type": "multipart/form-data; boundary=test" }),
    formData: async () => form,
  } as unknown as NextRequest;
}

describe("bff route handler", () => {
  beforeEach(() => {
    serverFetchMock.mockReset();
  });

  it("parses JSON args and returns serialized success envelope", async () => {
    serverFetchMock.mockResolvedValue({ id: "c1", title: "标题" });

    const request = bffRequest(
      "content",
      "fetchContentById",
      JSON.stringify({ args: ["c1"] }),
      "application/json",
    );

    const response = await bffPost(request);

    expect(serverFetchMock).toHaveBeenCalledWith("/api/contents/c1");
    await expect(response.json()).resolves.toEqual({
      ok: true,
      value: { id: "c1", title: "标题" },
    });
  });

  it("parses multipart File args", async () => {
    serverFetchMock.mockResolvedValue({
      id: "a1",
      fileName: "hello.txt",
      mimeType: "text/plain",
      sizeBytes: 5,
    });
    const file = new File(["hello"], "hello.txt", { type: "text/plain" });
    const form = new FormData();
    form.append(
      "payload",
      JSON.stringify({
        args: [
          "c1",
          { __drizzlepal_rpc__: "file", index: 0, name: "hello.txt", type: "text/plain" },
        ],
      }),
    );
    form.append("file_0", file, file.name);

    const response = await bffPost(fakeMultipartRequest(form));

    expect(serverFetchMock).toHaveBeenCalledTimes(1);
    const [path, options] = serverFetchMock.mock.calls[0] as [
      string,
      { method?: string; body?: FormData },
    ];
    expect(path).toBe("/api/contents/c1/attachments");
    expect(options.method).toBe("POST");
    expect(options.body).toBeInstanceOf(FormData);
    const uploaded = options.body?.get("file") as File;
    expect(uploaded.name).toBe("hello.txt");
    await expect(response.json()).resolves.toMatchObject({ ok: true });
  });

  it("serializes ApiError into failure envelope", async () => {
    serverFetchMock.mockRejectedValue(new ApiError("不存在", 404));
    const request = bffRequest(
      "content",
      "fetchContentById",
      JSON.stringify({ args: ["missing"] }),
      "application/json",
    );

    const response = await bffPost(request);

    await expect(response.json()).resolves.toEqual({
      ok: false,
      error: { name: "ApiError", message: "不存在", status: 404 },
    });
  });

  it("returns serializable 400 error for invalid request body", async () => {
    const request = bffRequest("content", "fetchContentById", "{", "application/json");

    const response = await bffPost(request);

    expect(response.status).toBe(400);
    await expect(response.json()).resolves.toMatchObject({
      ok: false,
      error: { status: 400 },
    });
    expect(serverFetchMock).not.toHaveBeenCalled();
  });
});
