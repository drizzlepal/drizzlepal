import { describe, expect, it, vi } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

import { CommentThread, type CommentDTO, type CommentCreateInput } from "@workspace/ui/components/comment-thread";

const baseComment = (overrides: Partial<CommentDTO> = {}): CommentDTO => ({
  id: "1",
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
  ...overrides,
});

function renderThread(comments: CommentDTO[], handlers: any = {}) {
  return render(
    <CommentThread
      targetType="POST"
      targetId="7001"
      currentUserId="2001"
      comments={comments}
      total={comments.length}
      page={1}
      size={20}
      onCreateComment={handlers.onCreateComment}
      onDeleteComment={handlers.onDeleteComment}
      onLikeToggle={handlers.onLikeToggle}
      onCommentChange={handlers.onCommentChange}
    />,
  );
}

function submitButtonOf(form: HTMLElement | null): HTMLButtonElement | undefined {
  return form?.querySelector<HTMLButtonElement>("button[type=submit]") ?? undefined;
}

describe("CommentThread", () => {
  it("renders comment list with author, content and like count", () => {
    const comments = [baseComment({ content: "好文", likeCount: 3 })];
    renderThread(comments);

    expect(screen.getByText("张三")).toBeInTheDocument();
    expect(screen.getByText("好文")).toBeInTheDocument();
    expect(screen.getByText("3")).toBeInTheDocument();
    expect(screen.getByText(/共 1 条/)).toBeInTheDocument();
  });

  it("creates a top-level comment and notifies onCommentChange", async () => {
    const onCreateComment = vi.fn().mockResolvedValue({
      id: "9",
      targetType: "POST",
      targetId: "7001",
      authorId: "2001",
      authorName: "我",
      parentId: null,
      content: "新评论",
      likeCount: 0,
      status: "NORMAL",
      createdAt: "2026-10-22T12:00:00",
      children: [],
    });
    const onCommentChange = vi.fn();
    const comments = [baseComment()];
    renderThread(comments, { onCreateComment, onCommentChange });

    const user = userEvent.setup();
    const textarea = screen.getByPlaceholderText("写下你的评论...");
    await user.type(textarea, "新评论");
    const form = textarea.closest("form");
    fireEvent.click(submitButtonOf(form)!);

    await expect(onCreateComment).toHaveBeenCalledWith({
      targetType: "POST",
      targetId: "7001",
      content: "新评论",
    } as CommentCreateInput);
    expect(onCommentChange).toHaveBeenCalled();
    await waitFor(() => expect(textarea).toHaveValue(""));
  });

  it("replies to a top-level comment with parentId", async () => {
    const onCreateComment = vi.fn().mockResolvedValue({
      id: "10",
      targetType: "POST",
      targetId: "7001",
      authorId: "2001",
      authorName: "我",
      parentId: "1",
      content: "谢谢",
      likeCount: 0,
      status: "NORMAL",
      createdAt: "2026-10-22T12:05:00",
      children: [],
    });
    const comments = [baseComment({ id: "1" })];
    renderThread(comments, { onCreateComment });

    const user = userEvent.setup();
    // 先点评论项里的“回复”（此时回复表单尚未渲染，唯一匹配）
    const [replyButton] = screen.getAllByRole("button", { name: /回复/ });
    // 收窄 noUncheckedIndexedAccess 带来的 undefined；按钮缺失时先失败在这里，不弱化后续 onCreateComment 断言
    expect(replyButton).toBeDefined();
    fireEvent.click(replyButton!);
    const replyTextarea = await screen.findByPlaceholderText("写下回复...");
    await user.type(replyTextarea, "谢谢");
    const replyForm = replyTextarea.closest("form");
    fireEvent.click(submitButtonOf(replyForm)!);

    await expect(onCreateComment).toHaveBeenCalledWith({
      targetType: "POST",
      targetId: "7001",
      parentId: "1",
      content: "谢谢",
    } as CommentCreateInput);
  });

  it("toggles like and calls onLikeToggle", () => {
    const onLikeToggle = vi.fn();
    const comments = [baseComment({ likeCount: 3 })];
    renderThread(comments, { onLikeToggle });

    fireEvent.click(screen.getByRole("button", { name: /点赞/ }));
    expect(onLikeToggle).toHaveBeenCalledWith("1");
  });

  it("deletes own comment after confirm", async () => {
    const onDeleteComment = vi.fn().mockResolvedValue(undefined);
    const comments = [baseComment({ id: "1", authorId: "2001" })];
    renderThread(comments, { onDeleteComment });

    const user = userEvent.setup();
    fireEvent.click(screen.getByRole("button", { name: /删除/ }));
    const confirmBtn = await screen.findByRole("button", { name: "确认" });
    await user.click(confirmBtn);

    await expect(onDeleteComment).toHaveBeenCalledWith("1");
  });
});
