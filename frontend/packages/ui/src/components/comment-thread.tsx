"use client";

import * as React from "react";
import { Button } from "@workspace/ui/components/button";
import { Badge } from "@workspace/ui/components/badge";
import { Textarea } from "@workspace/ui/components/textarea";
import { useConfirm } from "@workspace/ui/components/confirm";
import { toast } from "@workspace/ui/lib/sonner";
import { cn } from "@workspace/ui/lib/utils";
import { MessageCircle, MoreHorizontal, Trash2, ThumbsUp, Reply } from "lucide-react";

// ============ Types aligned with docs/contracts/message-comment-api.md ============

export interface CommentDTO {
  id: string;
  targetType: string;
  targetId: string;
  authorId: string;
  authorName: string;
  parentId?: string | null;
  content: string;
  likeCount: number;
  status: string;
  createdAt: string;
  /** 嵌套子评论（一级回复），最多 2 层，一级回复的 children 为空。 */
  children?: CommentDTO[];
}

export interface CommentCreateInput {
  targetType: string;
  targetId: string;
  parentId?: string | null;
  content: string;
}

export interface CommentPageQuery {
  targetType: string;
  targetId: string;
  page: number;
  size: number;
}

export interface CommentThreadProps {
  /** 目标资源类型（如 POST / VIDEO / PRODUCT）。 */
  targetType: string;
  /** 目标资源主键 ID。 */
  targetId: string;
  /** 当前登录用户 ID，用于判断是否可编辑/删除。 */
  currentUserId: string;
  /** 当前页评论列表（已由父级按 targetType/targetId 分页加载）。 */
  comments: CommentDTO[];
  /** 当前用户已点赞的评论 ID 集合（用于高亮点赞状态）。 */
  likedIds?: ReadonlySet<string>;
  total: number;
  page: number;
  size: number;
  loading?: boolean;
  /** 加载/切换分页时由父级调用，query 页码从 1 开始。 */
  onLoadComments?: (query: CommentPageQuery) => void | Promise<void>;
  onPageChange?: (page: number) => void;
  /** 发表顶层评论或回调，解析值为后端返回的完整 CommentDTO。 */
  onCreateComment?: (cmd: CommentCreateInput) => void | Promise<CommentDTO | undefined>;
  onDeleteComment?: (commentId: string) => void | boolean | Promise<void | boolean>;
  onLikeToggle?: (commentId: string) => void | Promise<void>;
  /** 新增评论成功后通知父级（可选），由父级把新评论插入列表并刷新。 */
  onCommentChange?: (comment: CommentDTO) => void;
}

function formatTime(value: string): string {
  return new Date(value).toLocaleString("zh-CN", {
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function authorInitial(name: string): string {
  return (name ?? "").charAt(0) || "?";
}

const CommentItem = React.memo(
  ({
    comment,
    currentUserId,
    likedIds,
    depth = 0,
    onLikeToggle,
    onDeleteComment,
    onReply,
  }: {
    comment: CommentDTO;
    currentUserId: string;
    likedIds?: ReadonlySet<string>;
    depth?: number;
    onLikeToggle?: (commentId: string) => void | Promise<void>;
    onDeleteComment?: (commentId: string) => void | boolean | Promise<void | boolean>;
    onReply?: (comment: CommentDTO) => void;
  }) => {
    const isOwn = comment.authorId === currentUserId;
    const isTopLevel = depth === 0;
    const liked = likedIds?.has(comment.id) ?? false;
    // children 为可选字段，取出到局部常量以便 TS 在渲染分支里收窄（最多 2 层嵌套，一级回复无 children）。
    const childComments = comment.children;

    return (
      <div
        data-slot="comment-item"
        data-depth={depth}
        className={cn(
          "comment-item flex gap-3 border-b border-border/50 last:border-b-0 pt-3 pb-4",
          depth > 0 && "pl-6 border-l border-border/30",
        )}
      >
        <div className="shrink-0 flex h-8 w-8 flex-shrink-0 items-center justify-center rounded-full bg-muted text-muted-foreground text-[0.75rem] font-medium">
          {authorInitial(comment.authorName)}
        </div>
        <div className="min-w-0 flex-1 flex-col">
          <div className="flex items-center gap-2">
            <span className="text-sm font-medium text-foreground truncate">
              {comment.authorName}
            </span>
            {comment.status !== "NORMAL" && (
              <Badge variant="outline" className="text-[0.6875rem]">
                {comment.status}
              </Badge>
            )}
            <span className="ml-auto shrink-0 text-[0.75rem] text-muted-foreground">
              {formatTime(comment.createdAt)}
            </span>
          </div>
          <div className="mt-1 text-sm text-foreground break-words whitespace-pre-wrap">
            {comment.content}
          </div>
          <div className="mt-2.5 flex items-center gap-3">
            <Button
              variant="ghost"
              size="icon-sm"
              className={cn("h-6 w-6 p-0", liked && "text-primary")}
              onClick={() => onLikeToggle?.(comment.id)}
              disabled={comment.likeCount < 0}
              aria-label={`点赞（${comment.likeCount}）`}
              aria-pressed={liked}
            >
              <ThumbsUp className={cn("h-3.5 w-3.5", liked && "fill-current")} />
              <span className="sr-only">点赞</span>
            </Button>
            <span className="text-xs text-muted-foreground">
              {comment.likeCount}
            </span>
            {isTopLevel && (
              <span className="text-xs text-muted-foreground">·</span>
            )}
            {isTopLevel && (
              <Button
                variant="ghost"
                size="icon-sm"
                className="h-6 w-6 p-0"
                onClick={() => onReply?.(comment)}
                aria-label="回复"
              >
                <Reply className="h-3.5 w-3.5" />
                <span className="sr-only">回复</span>
              </Button>
            )}
            {isOwn && (
              <Button
                variant="ghost"
                size="icon-sm"
                className="h-6 w-6 p-0 text-muted-foreground hover:text-destructive"
                onClick={() => onDeleteComment?.(comment.id)}
                aria-label="删除"
              >
                <Trash2 className="h-3.5 w-3.5" />
                <span className="sr-only">删除</span>
              </Button>
            )}
          </div>
          {childComments !== undefined && childComments.length > 0 && (
            <div className="mt-3 space-y-2">
              {childComments.map((child) => (
                <CommentItem
                  key={child.id}
                  comment={child}
                  currentUserId={currentUserId}
                  likedIds={likedIds}
                  depth={depth + 1}
                  onLikeToggle={onLikeToggle}
                  onDeleteComment={onDeleteComment}
                />
              ))}
            </div>
          )}
        </div>
      </div>
    );
  },
);
CommentItem.displayName = "CommentItem";

export function CommentThread({
  targetType,
  targetId,
  currentUserId,
  comments,
  likedIds,
  total,
  page,
  size,
  loading = false,
  onLoadComments,
  onPageChange,
  onCreateComment,
  onDeleteComment,
  onLikeToggle,
  onCommentChange,
}: CommentThreadProps) {
  const [content, setContent] = React.useState("");
  const [replyingTo, setReplyingTo] = React.useState<string | undefined>();
  const [replyContent, setReplyContent] = React.useState<Record<string, string>>({});
  const [submitting, setSubmitting] = React.useState(false);
  const confirm = useConfirm();

  const handleCreate = React.useCallback(
    async (event: React.FormEvent) => {
      event.preventDefault();
      const next = content.trim();
      if (!next) return;
      setSubmitting(true);
      try {
        const created = await onCreateComment?.({
          targetType,
          targetId,
          content: next,
        });
        // 仅在真正创建成功时清空输入并提示，失败时保留用户已输入内容
        if (created) {
          setContent("");
          onCommentChange?.(created);
          toast("发表成功");
        }
      } catch {
        toast("发表失败，请稍后再试");
      } finally {
        setSubmitting(false);
      }
    },
    [content, targetType, targetId, onCreateComment, onCommentChange],
  );

  const handleReplyStart = (comment: CommentDTO) => {
    setReplyingTo(comment.id);
  };

  const handleReplySubmit = React.useCallback(
    async (parent: CommentDTO, event: React.FormEvent) => {
      event.preventDefault();
      const next = replyContent[parent.id]?.trim();
      if (!next) return;
      setSubmitting(true);
      try {
        const created = await onCreateComment?.({
          targetType,
          targetId,
          parentId: parent.id,
          content: next,
        });
        if (created) {
          setReplyContent({});
          setReplyingTo(undefined);
          onCommentChange?.(created);
          toast("回复成功");
        }
      } catch {
        toast("回复失败，请稍后再试");
      } finally {
        setSubmitting(false);
      }
    },
    [replyContent, targetType, targetId, onCreateComment, onCommentChange],
  );

  const handleDelete = async (commentId: string) => {
    const confirmed = await confirm.confirm({
      title: "确认删除",
      description: "确定要删除这条评论吗？此操作无法撤销。",
      confirmVariant: "destructive",
    });
    if (!confirmed) return;
    try {
      setSubmitting(true);
      const deleted = await onDeleteComment?.(commentId);
      // 父级返回 false 表示删除失败且已提示错误，不再误报删除成功
      if (deleted === false) return;
      toast("删除成功");
    } catch {
      toast("删除失败，请稍后再试");
    } finally {
      setSubmitting(false);
    }
  };

  const handleLike = (commentId: string) => {
    onLikeToggle?.(commentId);
  };

  const loadMore = () => {
    onLoadComments?.({ targetType, targetId, page: page + 1, size });
  };

  return (
    <section
      data-slot="comment-thread"
      className="comment-thread flex flex-col gap-4 text-dp-sm"
    >
      <div className="flex items-center gap-2">
        <MessageCircle className="h-4 w-4 shrink-0" />
        <h3 className="text-sm font-semibold text-foreground">评论</h3>
        <Badge variant="secondary">{total}</Badge>
      </div>

      <form onSubmit={handleCreate} className="flex flex-col gap-2">
        <Textarea
          value={content}
          onChange={(e) => setContent(e.target.value)}
          placeholder="写下你的评论..."
          rows={2}
          className="min-h-[4.5rem] resize-y"
          disabled={submitting}
        />
        <div className="flex items-center gap-2">
          <span className="text-xs text-muted-foreground">
            最多 2 层嵌套回复（顶层评论 + 一级回复）
          </span>
          <Button
            type="submit"
            disabled={!content.trim() || submitting || !onCreateComment}
            className="ml-auto"
          >
            {submitting ? "发表中..." : "发表"}
          </Button>
        </div>
      </form>

      <div className="flex flex-col gap-3">
        {comments.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-6 text-center text-muted-foreground">
            <MoreHorizontal className="h-5 w-5 mb-2 opacity-50" />
            <p>暂无评论，抢沙发～</p>
          </div>
        ) : (
          comments.map((comment) => (
            <CommentItem
              key={comment.id}
              comment={comment}
              currentUserId={currentUserId}
              likedIds={likedIds}
              onLikeToggle={handleLike}
              onDeleteComment={handleDelete}
              onReply={handleReplyStart}
            />
          ))
        )}

        {replyingTo !== undefined && comments.some((c) => c.id === replyingTo) && (
          <div className="flex flex-col gap-2 pl-8 pt-2 border-l border-border/30">
            <form
              onSubmit={(e) =>
                handleReplySubmit(
                  comments.find((c) => c.id === replyingTo)!,
                  e,
                )
              }
              className="flex flex-col gap-2"
            >
              <Textarea
                value={replyContent[replyingTo!] ?? ""}
                onChange={(e) => {
                  const id = replyingTo!;
                  setReplyContent({ ...replyContent, [id]: e.target.value });
                }}
                placeholder="写下回复..."
                rows={2}
                className="min-h-[3rem] resize-y"
                disabled={submitting}
              />
              <div className="flex items-center gap-2">
                <Button
                  type="submit"
                  disabled={!replyContent[replyingTo!]?.trim() || submitting}
                  className="ml-auto"
                >
                  {submitting ? "回复中..." : "回复"}
                </Button>
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => {
                    setReplyingTo(undefined);
                    setReplyContent({});
                  }}
                  className="ml-2 h-[2.25rem]"
                >
                  取消
                </Button>
              </div>
            </form>
          </div>
        )}
      </div>

      {total > 0 && (
        <div className="flex items-center justify-between gap-2">
          <span className="text-xs text-muted-foreground">
            共 {total} 条
          </span>
          <div className="flex items-center gap-2">
            {onPageChange && (
              <Button
                variant="outline"
                size="sm"
                disabled={loading || page * size >= total}
                onClick={loadMore}
              >
                {loading ? "加载中..." : "查看更多"}
              </Button>
            )}
          </div>
        </div>
      )}

      {confirm.open && <confirm.ConfirmDialog />}
    </section>
  );
}
