// Content domain - infrastructure port exposed to the app shell.

export { createContentApi } from "./content-api";

export type {
  Content,
  ContentAttachment,
  ContentHighlight,
  ContentRevision,
  ContentStatus,
  ContentTag,
  ContentTagTreeNode,
  ContentType,
  ContentVisibility,
} from "../domain";

export type {
  ContentFormState,
  ContentPageResponse,
  ContentPayload,
  ContentQuery,
  ContentUpdatePayload,
  ShareResponse,
} from "../application";
