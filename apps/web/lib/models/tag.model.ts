// Tag model types

export interface TagCategory {
  id: string;
  name: string;
  slug: string;
  description: string;
  /** Color in rgba format, e.g., rgba(255, 0, 0, 1) */
  color: string;
  parentId?: string;
  createdAt: Date;
  updatedAt: Date;
}

export interface Tag {
  id: string;
  name: string;
  slug: string;
  categoryId: string;
  categoryName: string;
  /** Color in rgba format, e.g., rgba(255, 0, 0, 1) */
  color: string;
  createdAt: Date;
  updatedAt: Date;
}

export interface TagFilter {
  keyword?: string;
  categoryId?: string | "all";
  color?: string | "all";
  page?: number;
  pageSize?: number;
}

export interface TagListResponse {
  data: TagCategory[] | Tag[];
  total: number;
  page: number;
  pageSize: number;
}

export const tagColors = [
  { value: "red", label: "红色" },
  { value: "orange", label: "橙色" },
  { value: "green", label: "绿色" },
  { value: "blue", label: "蓝色" },
  { value: "purple", label: "紫色" },
  { value: "cyan", label: "青色" },
  { value: "gray", label: "灰色" },
] as const;

export const categoryOptions = [
  { value: "all", label: "全部分类" },
  { value: "1", label: "工作" },
  { value: "2", label: "个人" },
  { value: "3", label: "会议" },
  { value: "4", label: "学习" },
] as const;
