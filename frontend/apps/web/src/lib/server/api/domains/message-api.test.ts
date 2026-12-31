import { afterEach, describe, expect, it, vi, beforeEach } from "vitest";

vi.mock("@/lib/server/http/fetch", () => ({
  serverFetch: vi.fn(),
}));

import { serverFetch } from "@/lib/server/http/fetch";
import {
  fetchMessages,
  markMessageRead,
  markAllMessagesRead,
  fetchComments,
  createComment,
  deleteComment,
} from "@/lib/client/apis/message-api";

const mockedServerFetch = serverFetch as ReturnType<typeof vi.fn>;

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
  // 这些用例验证服务端调用直接经过 serverFetch
  vi.stubGlobal("window", undefined);
  vi.resetAllMocks();
});

afterEach(() => {
  vi.unstubAllGlobals();
});

describe("fetchMessages", () => {
  it("queries page 1 with default size", async () => {
    mockedServerFetch.mockResolvedValue(messagePageResult);

    const result = await fetchMessages({ page: 1, size: 20 });

    expect(mockedServerFetch).toHaveBeenCalledWith(
      "/api/message/messages?page=1&size=20",
    );
    expect(result).toEqual(messagePageResult);
  });

  it("passes readStatus and relatedId when provided", async () => {
    mockedServerFetch.mockResolvedValue(messagePageResult);

    await fetchMessages({ page: 2, size: 10, readStatus: false, relatedId: "7" });

    expect(mockedServerFetch).toHaveBeenCalledWith(
      "/api/message/messages?page=2&size=10&readStatus=false&relatedId=7",
    );
  });

  it("omits optional filters when undefined", async () => {
    mockedServerFetch.mockResolvedValue(messagePageResult);

    await fetchMessages({ page: 1, size: 20 });

    expect(mockedServerFetch).toHaveBeenCalledWith(
      "/api/message/messages?page=1&size=20",
    );
  });
});

describe("markMessageRead", () => {
  it("posts to the per-message read endpoint and returns updated DTO", async () => {
    const updated = { ...messagePageResult.records[0], readStatus: true };
    mockedServerFetch.mockResolvedValue(updated);

    const result = await markMessageRead("1001");

    expect(mockedServerFetch).toHaveBeenCalledWith(
      "/api/message/messages/1001/read",
      { method: "POST" },
    );
    expect(result).toEqual(updated);
    expect(result.readStatus).toBe(true);
  });
});

describe("markAllMessagesRead", () => {
  it("posts without body to mark all as read", async () => {
    mockedServerFetch.mockResolvedValue({ success: true, processedCount: 3 });

    const result = await markAllMessagesRead();

    expect(mockedServerFetch).toHaveBeenCalledWith(
      "/api/message/messages/read-all",
      { method: "POST" },
    );
    expect(result).toEqual({ success: true, processedCount: 3 });
  });

  it("posts messageIds body when provided", async () => {
    mockedServerFetch.mockResolvedValue({ success: true, processedCount: 2 });

    await markAllMessagesRead(["1001", "1002"]);

    expect(mockedServerFetch).toHaveBeenCalledWith(
      "/api/message/messages/read-all",
      { method: "POST", body: JSON.stringify(["1001", "1002"]) },
    );
  });
});

describe("fetchComments", () => {
  it("queries comments by target with pagination", async () => {
    mockedServerFetch.mockResolvedValue(commentPageResult);

    const result = await fetchComments({
      targetType: "POST",
      targetId: "7001",
      page: 1,
      size: 20,
    });

    expect(mockedServerFetch).toHaveBeenCalledWith(
      "/api/message/comments?targetType=POST&targetId=7001&page=1&size=20",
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
    mockedServerFetch.mockResolvedValue(created);

    const result = await createComment({
      targetType: "POST",
      targetId: "7001",
      parentId: "5001",
      content: "谢谢夸奖",
    });

    expect(mockedServerFetch).toHaveBeenCalledWith("/api/message/comments", {
      method: "POST",
      body: JSON.stringify({
        targetType: "POST",
        targetId: "7001",
        parentId: "5001",
        content: "谢谢夸奖",
      }),
    });
    expect(result).toEqual(created);
  });
});

describe("deleteComment", () => {
  it("deletes by comment id with no body", async () => {
    mockedServerFetch.mockResolvedValue(undefined);

    await deleteComment("5002");

    expect(mockedServerFetch).toHaveBeenCalledWith(
      "/api/message/comments/5002",
      { method: "DELETE" },
    );
  });
});
