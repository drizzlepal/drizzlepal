// Tool domain - entities, enums and constants - match backend domains/tool
// contract. Pure domain layer.

/**
 * 「工具相关」标签类别 ID（tag seed 层级：工具相关 cat-tool，与系统内置同级）。
 * 工具选择/管理标签仅限定该类别子树下的类别与标签。
 */
export const TOOL_TAG_CATEGORY_ID = "cat-tool";

export type ToolCategory =
  | "ENCODING"
  | "CRYPTO"
  | "FORMAT"
  | "COLOR"
  | "PATH"
  | "IMAGE"
  | "ID_PHOTO"
  | "NETWORK"
  | "LIFE";

export const TOOL_CATEGORIES: ToolCategory[] = [
  "ENCODING",
  "CRYPTO",
  "FORMAT",
  "COLOR",
  "PATH",
  "IMAGE",
  "ID_PHOTO",
  "NETWORK",
  "LIFE",
];

export const TOOL_CATEGORY_LABELS: Record<ToolCategory, string> = {
  ENCODING: "编码解码",
  CRYPTO: "加解密",
  FORMAT: "格式化",
  COLOR: "颜色",
  PATH: "路径",
  IMAGE: "图片",
  ID_PHOTO: "证件照",
  NETWORK: "网络",
  LIFE: "生活",
};

/** 工具标签（跨域标签读模型：多类别 List，与 schedule 的 categoryIds 对齐）。 */
export interface ToolTag {
  id: string;
  name: string;
  categoryIds: string[];
  color?: string | null;
  description?: string | null;
}

export interface ToolTagTreeNode {
  id: string;
  name: string;
  parentId: string | null;
  sort: number;
  description?: string | null;
  children: ToolTagTreeNode[];
  tags: ToolTag[];
}

/** 工具（内置注册表项）。 */
export interface Tool {
  id: string;
  code: string;
  name: string;
  description: string;
  category: ToolCategory;
  /** 图标引用：`att:<attachmentId>`（内容附件）或空。 */
  icon?: string | null;
  enabled: boolean;
  sortOrder: number;
  builtIn: boolean;
  tags?: ToolTag[];
}

export function isToolCategory(value: string): value is ToolCategory {
  return (TOOL_CATEGORIES as string[]).includes(value);
}

export function categoryLabel(category: string): string {
  return isToolCategory(category) ? TOOL_CATEGORY_LABELS[category] : category;
}
