// Resource model types

export type ResourceType = "tag" | "category";

export interface Resource {
  id: string;
  name: string;
  type: ResourceType;
  referenceId: string; // ID of the tag or category this resource references
  referenceIds?: string[]; // Multiple IDs for multi-select
  createdAt: Date;
  updatedAt: Date;
}

export interface ResourceFilter {
  keyword?: string;
  type?: ResourceType | "all";
  /** Filter by tag/category ID */
  tagId?: string;
  /** Whether the tagId refers to a category (true) or tag (false) */
  isCategory?: boolean;
  page?: number;
  pageSize?: number;
}

export interface ResourceListResponse {
  data: Resource[];
  total: number;
  page: number;
  pageSize: number;
}
