import { afterEach, describe, expect, it, vi, beforeEach } from "vitest";

const { fetchMock } = vi.hoisted(() => ({
  fetchMock: vi.fn(),
}));

vi.mock("next/headers", () => ({
  cookies: vi.fn(() => ({
    get: vi.fn(() => ({ value: undefined })),
  })),
  headers: vi.fn(() => ({
    get: vi.fn(() => undefined),
  })),
}));

globalThis.fetch = fetchMock;
vi.stubGlobal("window", undefined);

function mockApiResponse(value: unknown, status = 200) {
  fetchMock.mockResolvedValue(
    new Response(JSON.stringify({ ok: true, value }), {
      status,
      headers: { "Content-Type": "application/json" },
    }),
  );
}

import {
  fetchMessages,
  markMessageRead,
  markAllMessagesRead,
  fetchComments,
  createComment,
  deleteComment,
} from "@/lib/client/apis/message-api";

const messagePageResult = {
  records: [
    {
      id: "1001",
      receiverId: "2001",
      senderId: "2002",
      content: "您有一条新的系统通知",
      type: "SYSTEM",
      readStatus: false,
      relatedId: "3001",
      createdAt: "2026-10-22T10:15:30",
    },
  ],
  total: 1,
  page: 1,
  size: 20,
};

const commentPageResult = {
  records: [
    {
      id: "5001",
      targetType: "POST",
      targetId: "7001",
      authorId: "2003",
      authorName: "张三",
      parentId: null,
      content: "这篇文章写得很好",
      likeCount: 12,
      status: "NORMAL",
      createdAt: "2026-10-22T11:00:00",
      children: [],
    },
  ],
  total: 1,
  page: 1,
  size: 20,
};

beforeEach(() => {
  // 服务端调用统一走 /api/bff/message/{method} → Route Handler
  fetchMock.mockReset();
  mockApiResponse({});
});

afterEach(() => {
  vi.unstubAllGlobals();
});

describe("fetchMessages", () => {
  it("queries page 1 with default size", async () => {
    mockApiResponse(messagePageResult);

    const result = await fetchMessages({ page: 1, size: 20 });

    expect(fetchMock).toHaveBeenCalledWith(
      "/api/bff/message/fetchMessages",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: [{ page: 1, size: 20 }] }),
      }),
    );
    expect(result).toEqual(messagePageResult);
  });

  it("passes readStatus and relatedId when provided", async () => {
    mockApiResponse(messagePageResult);

    await fetchMessages({ page: 2, size: 10, readStatus: false, relatedId: "7" });

    expect(fetchMock).toHaveBeenCalledWith(
      "/api/bff/message/fetchMessages",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          args: [{ page: 2, size: 10, readStatus: false, relatedId: "7" }],
        }),
      }),
    );
  });

  it("omits optional filters when undefined", async () => {
    mockApiResponse(messagePageResult);

    await fetchMessages({ page: 1, size: 20 });

    expect(fetchMock).toHaveBeenCalledWith(
      "/api/bff/message/fetchMessages",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: [{ page: 1, size: 20 }] }),
      }),
    );
  });
});

describe("markMessageRead", () => {
  it("posts to the per-message read endpoint and returns updated DTO", async () => {
    const updated = { ...messagePageResult.records[0], readStatus: true };
    mockApiResponse(updated);

    const result = await markMessageRead("1001");

    expect(fetchMock).toHaveBeenCalledWith(
      "/api/bff/message/markMessageRead",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: ["1001"] }),
      }),
    );
    expect(result).toEqual(updated);
    expect(result.readStatus).toBe(true);
  });
});

describe("markAllMessagesRead", () => {
  it("posts without body to mark all as read", async () => {
    mockApiResponse({ success: true, processedCount: 3 });

    const result = await markAllMessagesRead();

    expect(fetchMock).toHaveBeenCalledWith(
      "/api/bff/message/markAllMessagesRead",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: [] }),
      }),
    );
    expect(result).toEqual({ success: true, processedCount: 3 });
  });

  it("posts messageIds body when provided", async () => {
    mockApiResponse({ success: true, processedCount: 2 });

    await markAllMessagesRead(["1001", "1002"]);

    expect(fetchMock).toHaveBeenCalledWith(
      "/api/bff/message/markAllMessagesRead",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: [["1001", "1002"]] }),
      }),
    );
  });
});

describe("fetchComments", () => {
  it("queries comments by target with pagination", async () => {
    mockApiResponse(commentPageResult);

    const result = await fetchComments({
      targetType: "POST",
      targetId: "7001",
      page: 1,
      size: 20,
    });

    expect(fetchMock).toHaveBeenCalledWith(
      "/api/bff/message/fetchComments",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          args: [{ targetType: "POST", targetId: "7001", page: 1, size: 20 }],
        }),
      }),
    );
    expect(result).toEqual(commentPageResult);
  });
});

describe("createComment", () => {
  it("posts the create command and returns the created comment", async () => {
    const created: any = {
      id: "5002",
      targetType: "POST",
      targetId: "7001",
      authorId: "2001",
      authorName: "李四",
      parentId: "5001",
      content: "谢谢夸奖",
      likeCount: 0,
      status: "NORMAL",
      createdAt: "2026-10-22T11:05:00",
      children: [],
    };
    mockApiResponse(created);

    const result = await createComment({
      targetType: "POST",
      targetId: "7001",
      parentId: "5001",
      content: "谢谢夸奖",
    });

    expect(fetchMock).toHaveBeenCalledWith(
      "/api/bff/message/createComment",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          args: [
            {
              targetType: "POST",
              targetId: "7001",
              parentId: "5001",
              content: "谢谢夸奖",
            },
          ],
        }),
      }),
    );
    expect(result).toEqual(created);
  });
});

describe("deleteComment", () => {
  it("deletes by comment id with no body", async () => {
    mockApiResponse(undefined);

    await deleteComment("5002");

    expect(fetchMock).toHaveBeenCalledWith(
      "/api/bff/message/deleteComment",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: ["5002"] }),
      }),
    );
  });
});
