// Message API - composition root for the message/comment domain.
// Binds the message/comment HTTP contract to the Next.js server transport
// (serverFetch). Contract: docs/contracts/message-comment-api.md.
//
// Endpoints:
//   GET    /api/message/messages              -> PageResult<MessageDTO>
//   POST   /api/message/messages/:id/read     -> MessageDTO
//   POST   /api/message/messages/read-all     -> { success, processedCount }
//   GET    /api/message/comments              -> PageResult<CommentDTO>
//   POST   /api/message/comments              -> CommentDTO (201)
//   DELETE /api/message/comments/:id          -> 204

"use server";

import { toQueryString } from "@workspace/commons/utils/query";
import { serverFetch } from "./server/fetch";

// ============ Types aligned with docs/contracts/message-comment-api.md ============

export interface MessageDTO {
  id: string;
  receiverId: string;
  senderId: string;
  content: string;
  type: string;
  readStatus: boolean;
  relatedId?: string | null;
  createdAt: string;
}

export interface MessagePageQuery {
  page: number;
  size: number;
  readStatus?: boolean;
  relatedId?: string;
}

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
  children?: CommentDTO[];
}

export interface CommentCreateCmd {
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

export interface MarkAllReadResult {
  success: boolean;
  processedCount: number;
}

// ============ Server actions ============

/** 查询我的未读消息总数（GET /api/message/messages/unread-count）。需后端配套接口。 */
export async function fetchUnreadCount(): Promise<{ count: number }> {
  return serverFetch<{ count: number }>(`/api/message/messages/unread-count`);
}

/** 发送站内信（POST /api/message/messages）。需后端配套接口。 */
export interface SendMessageCmd {
  receiverId: string;
  content: string;
  type?: string | null;
  relatedId?: string | null;
}
export async function sendMessage(cmd: SendMessageCmd): Promise<MessageDTO> {
  return serverFetch<MessageDTO>(`/api/message/messages`, {
    method: "POST",
    body: JSON.stringify(cmd),
  });
}

/** 评论点赞/取消点赞（POST /api/message/comments/:commentId/like）。需后端配套接口。 */
export async function toggleCommentLike(commentId: string): Promise<{
  likeCount: number;
  liked: boolean;
}> {
  return serverFetch<{ likeCount: number; liked: boolean }>(
    `/api/message/comments/${commentId}/like`,
    { method: "POST" },
  );
}

/** 通知偏好类型 */
export interface NotificationPref {
  type: string;
  label: string;
  enabled: boolean;
}

export interface NotificationPrefs {
  system: boolean;
  notice: boolean;
  mention: boolean;
  like: boolean;
  commentReply: boolean;
}

/** 查询用户通知偏好（GET /api/message/settings/prefs）。需后端配套接口。 */
export async function fetchNotificationPrefs(): Promise<NotificationPrefs> {
  return serverFetch<NotificationPrefs>(`/api/message/settings/prefs`);
}

/** 更新用户通知偏好（PUT /api/message/settings/prefs）。需后端配套接口。 */
export async function updateNotificationPrefs(
  prefs: NotificationPrefs,
): Promise<NotificationPrefs> {
  return serverFetch<NotificationPrefs>(`/api/message/settings/prefs`, {
    method: "PUT",
    body: JSON.stringify(prefs),
  });
}

/** 分页查询我的站内消息（GET /api/message/messages）。分页页码从 1 开始。 */
export async function fetchMessages(query: MessagePageQuery) {
  return serverFetch<{
    records: MessageDTO[];
    total: number;
    page: number;
    size: number;
  }>(
    `/api/message/messages${toQueryString({
      page: query.page,
      size: query.size,
      ...(query.readStatus !== undefined
        ? { readStatus: String(query.readStatus) }
        : {}),
      ...(query.relatedId !== undefined ? { relatedId: query.relatedId } : {}),
    })}`,
  );
}

/** 标单条已读（POST /api/message/messages/:messageId/read）。 */
export async function markMessageRead(messageId: string): Promise<MessageDTO> {
  return serverFetch<MessageDTO>(
    `/api/message/messages/${messageId}/read`,
    { method: "POST" },
  );
}

/** 标全部已读（POST /api/message/messages/read-all）。不传 body 或传空数组表示全部。 */
export async function markAllMessagesRead(
  messageIds?: string[],
): Promise<MarkAllReadResult> {
  return serverFetch<MarkAllReadResult>(`/api/message/messages/read-all`, {
    method: "POST",
    ...(messageIds && messageIds.length > 0
      ? { body: JSON.stringify(messageIds) }
      : {}),
  });
}

/** 按目标分页查询评论（GET /api/message/comments，已嵌套子评论，最多 2 层）。 */
export async function fetchComments(query: CommentPageQuery) {
  return serverFetch<{
    records: CommentDTO[];
    total: number;
    page: number;
    size: number;
  }>(
    `/api/message/comments${toQueryString({
      targetType: query.targetType,
      targetId: query.targetId,
      page: query.page,
      size: query.size,
    })}`,
  );
}

/** 发表评论/回复（POST /api/message/comments，201，authorId 由后端自动填充）。 */
export async function createComment(cmd: CommentCreateCmd): Promise<CommentDTO> {
  return serverFetch<CommentDTO>(`/api/message/comments`, {
    method: "POST",
    body: JSON.stringify(cmd),
  });
}

/** 删除自己发的评论（DELETE /api/message/comments/:commentId，204 软删除）。 */
export async function deleteComment(commentId: string): Promise<void> {
  await serverFetch<void>(`/api/message/comments/${commentId}`, {
    method: "DELETE",
  });
}
