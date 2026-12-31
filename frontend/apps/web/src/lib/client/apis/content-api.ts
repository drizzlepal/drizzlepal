// Content API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-content/infrastructure) to the Next.js
// server transport (serverFetch), routed through the centralized Server Action
// error middleware.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/content-api")>("content");

export const fetchContentPage = api.fetchContentPage;
export const fetchContentTagTree = api.fetchContentTagTree;
export const reindexContentIndex = api.reindexContentIndex;
export const fetchContentById = api.fetchContentById;
export const createContent = api.createContent;
export const updateContent = api.updateContent;
export const deleteContent = api.deleteContent;
export const publishContent = api.publishContent;
export const unpublishContent = api.unpublishContent;
export const archiveContent = api.archiveContent;
export const unarchiveContent = api.unarchiveContent;
export const fetchContentAttachments = api.fetchContentAttachments;
export const uploadContentAttachment = api.uploadContentAttachment;
export const fetchContentAttachmentUrl = api.fetchContentAttachmentUrl;
export const deleteContentAttachment = api.deleteContentAttachment;
export const archiveContentAttachment = api.archiveContentAttachment;
export const restoreContentAttachment = api.restoreContentAttachment;
export const purgeContentAttachment = api.purgeContentAttachment;
export const fetchAllContentAttachments = api.fetchAllContentAttachments;
export const purgeArchivedContentAttachments = api.purgeArchivedContentAttachments;
export const createContentShare = api.createContentShare;
export const fetchSharedContent = api.fetchSharedContent;
export const fetchContentRevisions = api.fetchContentRevisions;
export const revertContentRevision = api.revertContentRevision;

export type {
  Content,
  ContentAttachment,
  ContentRevision,
  ContentTagTreeNode,
} from "@workspace/domains-content/domain";

export type {
  ContentPageResponse,
  ContentPayload,
  ContentQuery,
  ContentReindexResult,
  ContentUpdatePayload,
  ShareResponse,
} from "@workspace/domains-content/application";
