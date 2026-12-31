import { describe, expect, it, vi, beforeEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

const authMock = vi.hoisted(() => ({
  current: {
    user: { userId: "u1", anonymous: false } as {
      userId: string;
      anonymous?: boolean;
    } | null,
    hydrated: true,
  },
}));
vi.mock("@/components/auth-context", () => ({
  useAuth: () => authMock.current,
  notifySessionExpired: vi.fn(),
}));
vi.mock("@/lib/client/apis/message-api", () => ({
  fetchComments: vi.fn(),
  createComment: vi.fn(),
  deleteComment: vi.fn(),
}));
vi.mock("@workspace/ui/lib/sonner", () => ({ toast: vi.fn() }));

import { fetchComments, createComment, deleteComment } from "@/lib/client/apis/message-api";
import { toast as mockedToast } from "@workspace/ui/lib/sonner";
import { CommentList } from "@/components/comment-list";

const mockedFetchComments = fetchComments as ReturnType<typeof vi.fn>;
const mockedCreateComment = createComment as ReturnType<typeof vi.fn>;
const mockedDeleteComment = deleteComment as ReturnType<typeof vi.fn>;

const baseComment = (overrides: Record<string, unknown> = {}): Record<string, unknown> => ({
  id: "c1",
  targetType: "POST",
  targetId: "t1",
  authorId: "u1",
  authorName: "张三",
  parentId: null,
  content: "这篇文章写得很好",
  likeCount: 0,
  status: "NORMAL",
  createdAt: "2026-10-22T11:00:00",
  children: [],
  ...overrides,
});

beforeEach(() => {
  vi.resetAllMocks();
  authMock.current = { user: { userId: "u1", anonymous: false }, hydrated: true };
  mockedFetchComments.mockResolvedValue({
    records: [],
    total: 0,
    page: 1,
    size: 20,
  });
});

function renderList(targetType = "POST", targetId = "t1") {
  return render(<CommentList targetType={targetType} targetId={targetId} />);
}

function submitButtonOf(form: HTMLElement | null): HTMLButtonElement | undefined {
  return form?.querySelector<HTMLButtonElement>("button[type=submit]") ?? undefined;
}

describe("CommentList", () => {
  it("挂载时按 targetType/targetId 加载第 1 页评论", async () => {
    renderList();

    await waitFor(() =>
      expect(mockedFetchComments).toHaveBeenCalledWith({
        targetType: "POST",
        targetId: "t1",
        page: 1,
        size: 20,
      }),
    );
    expect(screen.getByText(/暂无评论/)).toBeInTheDocument();
  });

  it("发表顶层评论后调用 createComment，不携带 parentId", async () => {
    mockedCreateComment.mockResolvedValue(baseComment());
    renderList();

    const user = userEvent.setup();
    const textarea = screen.getByPlaceholderText("写下你的评论...");
    await user.type(textarea, "新评论");
    const form = textarea.closest("form");
    fireEvent.click(submitButtonOf(form)!);

    await expect(mockedCreateComment).toHaveBeenCalledWith({
      targetType: "POST",
      targetId: "t1",
      content: "新评论",
    });
    await waitFor(() => expect(textarea).toHaveValue(""));
  });

  it("发表成功后由 CommentThread 统一提示，且不会重复弹 toast", async () => {
    mockedCreateComment.mockResolvedValue(baseComment());
    renderList();

    const user = userEvent.setup();
    const textarea = screen.getByPlaceholderText("写下你的评论...");
    await user.type(textarea, "新评论");
    const form = textarea.closest("form");
    fireEvent.click(submitButtonOf(form)!);

    // comment-list 本身不再 toast；提示由 CommentThread 收到非空 CommentDTO 后统一发出（恰好 1 次）
    await waitFor(() => expect(mockedToast).toHaveBeenCalledWith("发表成功"));
    expect(mockedToast).toHaveBeenCalledTimes(1);
  });

  it("发表失败时由 CommentThread 提示失败", async () => {
    mockedCreateComment.mockRejectedValue(new Error("boom"));
    renderList();

    const user = userEvent.setup();
    const textarea = screen.getByPlaceholderText("写下你的评论...");
    await user.type(textarea, "新评论");
    const form = textarea.closest("form");
    fireEvent.click(submitButtonOf(form)!);

    await waitFor(() =>
      expect(mockedToast).toHaveBeenCalledWith("发表失败，请稍后再试"),
    );
  });

  it("匿名访客发表评论时提示请先登录且不调用后端", async () => {
    authMock.current = {
      user: { userId: "anonymous.user", anonymous: true },
      hydrated: true,
    };
    renderList();

    const user = userEvent.setup();
    const textarea = screen.getByPlaceholderText("写下你的评论...");
    await user.type(textarea, "匿名评论");
    const form = textarea.closest("form");
    fireEvent.click(submitButtonOf(form)!);

    await waitFor(() =>
      expect(mockedToast).toHaveBeenCalledWith("请先登录"),
    );
    expect(mockedCreateComment).not.toHaveBeenCalled();
    expect(textarea).toHaveValue("匿名评论");
  });

  it("删除自己发的评论后调用 deleteComment", async () => {
    mockedFetchComments.mockResolvedValue({
      records: [baseComment({ id: "c1", authorId: "u1" })],
      total: 1,
      page: 1,
      size: 20,
    });
    mockedDeleteComment.mockResolvedValue(undefined);
    renderList();

    const user = userEvent.setup();
    await waitFor(() =>
      expect(screen.getByText("这篇文章写得很好")).toBeInTheDocument(),
    );
    fireEvent.click(screen.getByRole("button", { name: /删除/ }));
    const confirmBtn = await screen.findByRole("button", { name: "确认" });
    await user.click(confirmBtn);

    await expect(mockedDeleteComment).toHaveBeenCalledWith("c1");
  });
});
