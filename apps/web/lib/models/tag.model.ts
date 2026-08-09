export interface TagCategory {
  id: string;
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
  color?: string | null;
  slug?: string;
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
  categoryId: string;
  color?: string | null;
  description?: string | null;
  categoryName?: string;
  slug?: string;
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
