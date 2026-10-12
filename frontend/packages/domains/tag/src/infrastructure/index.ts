// Tag domain - infrastructure port exposed to the app shell.

export { createTagApi } from "./tag-api";

export type {
  Tag,
  TagCategory,
  TagCategoryTreeNode,
} from "../domain";

export { tagColors } from "../domain";

export type {
  CategoryFormState,
  CreateTagCategoryPayload,
  CreateTagPayload,
  MergeTagPayload,
  TagFormState,
  TagPageQuery,
  UpdateTagCategoryPayload,
  UpdateTagPayload,
} from "../application";
