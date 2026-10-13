// Tag domain - entities, domain constants and the tag-category tree service.
// Pure domain layer: no framework, no transport, no runtime dependencies.

/**
 * 「资源标签」子树根类别 ID（tag seed 层级：系统内置 > 系统权限 cat-perm）。
 * 资源管理页仅展示该子树下的标签类别与标签。
 */
export const RESOURCE_TAG_CATEGORY_ID = "cat-perm";

export interface TagCategory {
  id: string;
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
  color?: string | null;
  slug?: string;
  builtIn?: boolean;
  createdAt?: Date;
  updatedAt?: Date;
}

export interface TagCategoryTreeNode extends TagCategory {
  sort: number;
  children: TagCategoryTreeNode[];
}

export interface Tag {
  id: string;
  name: string;
  /** 所属标签类别（多对多，后端 `tag_category_rel`）。 */
  categoryIds: string[];
  color?: string | null;
  description?: string | null;
  categoryName?: string;
  slug?: string;
  aliases?: string[];
  usageCount?: number;
  createdBy?: string | null;
  updatedBy?: string | null;
  builtIn?: boolean;
  createdAt?: Date;
  updatedAt?: Date;
}

export const tagColors = [
  { value: "#ef4444", label: "红色" },
  { value: "#f97316", label: "橙色" },
  { value: "#22c55e", label: "绿色" },
  { value: "#3b82f6", label: "蓝色" },
  { value: "#8b5cf6", label: "紫色" },
  { value: "#06b6d4", label: "青色" },
  { value: "#6b7280", label: "灰色" },
] as const;

// ============ Tag-category tree service ============

export const ROOT_VALUE = "__root__";
export const ALL_CATEGORIES = "__all__";

export interface CategoryTreeData {
  id: string;
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
  isRoot?: boolean;
  builtIn?: boolean;
}

export function flattenCategoryOptions(
  nodes: TagCategoryTreeNode[],
  depth = 0,
): Array<{ value: string; label: string }> {
  return nodes.flatMap((node) => [
    { value: node.id, label: `${"　".repeat(depth)}${node.name}` },
    ...flattenCategoryOptions(node.children, depth + 1),
  ]);
}

export function flattenCategoryIds(nodes: TagCategoryTreeNode[]): string[] {
  return nodes.flatMap((node) => [node.id, ...flattenCategoryIds(node.children)]);
}
