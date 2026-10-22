import { describe, expect, it, vi, beforeEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

vi.mock("@/components/auth-context", () => ({
  useAuth: () => ({ user: { userId: "u1" }, hydrated: true }),
}));
vi.mock("@/lib/message-api", () => ({
  fetchComments: vi.fn(),
  createComment: vi.fn(),
  deleteComment: vi.fn(),
}));
vi.mock("@workspace/ui/lib/sonner", () => ({ toast: vi.fn() }));

import { fetchComments, createComment, deleteComment } from "@/lib/message-api";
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

function submitButtonOf(form: HTMLElement | null): HTMLButtonElement | null {
  return form?.querySelector("button[type=submit]");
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
