"use client";

import * as React from "react";
import { useAuth } from "@/components/auth-context";
import {
  createComment,
  deleteComment,
  fetchComments,
  type CommentDTO,
  type CommentCreateCmd,
  type CommentPageQuery,
} from "@/lib/message-api";
import { CommentThread } from "@workspace/ui/components/comment-thread";
import { toast } from "@workspace/ui/lib/sonner";

export interface CommentListProps {
  /** 目标资源类型（如 POST / VIDEO / PRODUCT）。 */
  targetType: string;
  /** 目标资源主键 ID。 */
  targetId: string;
}

/** 评论列表客户端组件。
 *
 * 自身维护分页状态，直接调用 `fetchComments`/`createComment`/`deleteComment`
 * server action。仅需 `targetType`/`targetId` 即可独立复用，与 `MessageList`
 * 并无耦合。
 *
 * 功能：
 * - 按 targetType/targetId 加载评论列表（分页，页码从 1 开始）
 * - 发表顶层评论和回复（带 parentId）
 * - 仅对当前用户发布的评论显示删除按钮（删除权限由后端按 authorId == userId 再次校验）
 */
export function CommentList({
  targetType,
  targetId,
}: CommentListProps) {
  const { user } = useAuth();
  const currentUserId = user?.userId ?? "";

  const [comments, setComments] = React.useState<CommentDTO[]>([]);
  const [total, setTotal] = React.useState(0);
  const [page, setPage] = React.useState(1);
  const size = 20;
  const [loading, setLoading] = React.useState(false);

  const loadComments = React.useCallback(
    async (query: CommentPageQuery) => {
      setLoading(true);
      try {
        const result = await fetchComments(query);
        setComments(result.records);
        setTotal(result.total);
        setPage(result.page);
      } catch {
        toast("加载评论失败，请稍后再试");
      } finally {
        setLoading(false);
      }
    },
    [],
  );

  React.useEffect(() => {
    loadComments({ targetType, targetId, page: 1, size });
  }, [targetType, targetId, size, loadComments]);

  const handleCreate = React.useCallback(
    async (cmd: CommentCreateCmd) => {
      try {
        await createComment(cmd);
        toast("发表成功");
        // 刷新第 1 页，拿到后端填充的 id/authorId/authorName/createdAt 等字段
        await loadComments({ targetType, targetId, page: 1, size });
      } catch {
        toast("发表失败，请稍后再试");
      }
    },
    [targetType, targetId, size, loadComments],
  );

  const handleDelete = React.useCallback(
    async (commentId: string) => {
      try {
        await deleteComment(commentId);
        toast("删除成功");
        await loadComments({ targetType, targetId, page: 1, size });
      } catch {
        toast("删除失败，请稍后再试");
      }
    },
    [targetType, targetId, size, loadComments],
  );

  const handlePageChange = (nextPage: number) => {
    loadComments({ targetType, targetId, page: nextPage, size });
  };

  return (
    <CommentThread
      targetType={targetType}
      targetId={targetId}
      currentUserId={currentUserId}
      comments={comments}
      total={total}
      page={page}
      size={size}
      loading={loading}
      onLoadComments={loadComments}
      onPageChange={handlePageChange}
      onCreateComment={handleCreate}
      onDeleteComment={handleDelete}
    />
  );
}
