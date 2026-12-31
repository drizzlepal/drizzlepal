// Message API - composition root for the message/comment domain.
// Binds the message/comment HTTP contract to the Next.js server transport
// (serverFetch), routed through the centralized Server Action error middleware.
// Contract: docs/contracts/message-comment-api.md.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/message-api")>("message");

export const fetchUnreadCount = api.fetchUnreadCount;
export const sendMessage = api.sendMessage;
export const toggleCommentLike = api.toggleCommentLike;
export const fetchNotificationPrefs = api.fetchNotificationPrefs;
export const updateNotificationPrefs = api.updateNotificationPrefs;
export const fetchMessages = api.fetchMessages;
export const markMessageRead = api.markMessageRead;
export const markAllMessagesRead = api.markAllMessagesRead;
export const fetchComments = api.fetchComments;
export const createComment = api.createComment;
export const deleteComment = api.deleteComment;

export type {
  CommentCreateCmd,
  CommentDTO,
  CommentPageQuery,
  MarkAllReadResult,
  MessageDTO,
  MessagePageQuery,
  NotificationPref,
  NotificationPrefs,
  SendMessageCmd,
} from "../../server/api/domains/message-api";
