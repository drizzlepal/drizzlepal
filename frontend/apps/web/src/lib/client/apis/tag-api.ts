// Tag API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-tag/infrastructure) to the Next.js server
// transport (serverFetch), routed through the centralized Server Action error
// middleware.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/tag-api")>("tag");

export const fetchTagCategoryTree = api.fetchTagCategoryTree;
export const createTagCategory = api.createTagCategory;
export const updateTagCategory = api.updateTagCategory;
export const deleteTagCategory = api.deleteTagCategory;
export const fetchTags = api.fetchTags;
export const fetchTag = api.fetchTag;
export const createTag = api.createTag;
export const updateTag = api.updateTag;
export const deleteTag = api.deleteTag;
export const mergeTags = api.mergeTags;

export type { PageResult } from "@workspace/domains-common/domain";

export type { Tag, TagCategory, TagCategoryTreeNode } from "@workspace/domains-tag/domain";

export type {
  CreateTagCategoryPayload,
  CreateTagPayload,
  MergeTagPayload,
  TagPageQuery,
  UpdateTagCategoryPayload,
  UpdateTagPayload,
} from "@workspace/domains-tag/application";
