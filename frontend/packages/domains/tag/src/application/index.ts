// Tag application layer - command / query DTOs and form use-case logic that
// bound the tag domain to HTTP contracts and UI form state. No transport calls.

import { ROOT_VALUE } from "../domain";

export interface TagPageQuery {
  page?: number;
  size?: number;
  keyword?: string;
  categoryId?: string;
}

// ============ Tag commands ============

export interface CreateTagCategoryPayload {
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
}

export interface UpdateTagCategoryPayload {
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
}

export interface CreateTagPayload {
  name: string;
  slug?: string | null;
  categoryIds: string[];
  color?: string | null;
  description?: string | null;
  aliases?: string[] | null;
}

export interface UpdateTagPayload {
  name: string;
  slug?: string | null;
  categoryIds: string[];
  color?: string | null;
  description?: string | null;
  aliases?: string[] | null;
}

export interface MergeTagPayload {
  sourceId: string;
  targetId: string;
}

// ============ Tag form ============

export interface TagFormState {
  name: string;
  slug: string;
  categoryIds: string[];
  color: string;
  description: string;
  aliases: string;
}

export const EMPTY_TAG_FORM: TagFormState = {
  name: "",
  slug: "",
  categoryIds: [],
  color: "",
  description: "",
  aliases: "",
};

/** 标签默认颜色（未选择颜色时使用，与 ColorPicker 默认蓝色一致）。 */
export const DEFAULT_TAG_COLOR = "rgba(59, 130, 246, 1)";

/** 校验标签颜色是否为有效的非透明 CSS 颜色（#hex / rgb[a] / hsl[a]）。 */
export function isValidTagColor(value: string): boolean {
  const color = value.trim();
  if (!color) return false;
  if (/^#(?:[0-9a-f]{3}|[0-9a-f]{4}|[0-9a-f]{6}|[0-9a-f]{8})$/i.test(color)) {
    return true;
  }
  const rgb = /^rgba?\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*(?:,\s*(0|1|0?\.\d+)\s*)?\)$/i.exec(color);
  if (rgb) {
    const r = Number(rgb[1]);
    const g = Number(rgb[2]);
    const b = Number(rgb[3]);
    const a = rgb[4] === undefined ? 1 : Number(rgb[4]);
    return r <= 255 && g <= 255 && b <= 255 && a > 0 && a <= 1;
  }
  const hsl = /^hsla?\(\s*([\d.]+)\s*,\s*([\d.]+)%\s*,\s*([\d.]+)%\s*(?:,\s*(0|1|0?\.\d+)\s*)?\)$/i.exec(color);
  if (hsl) {
    const h = Number(hsl[1]);
    const s = Number(hsl[2]);
    const l = Number(hsl[3]);
    const a = hsl[4] === undefined ? 1 : Number(hsl[4]);
    return h >= 0 && h <= 360 && s >= 0 && s <= 100 && l >= 0 && l <= 100 && a > 0 && a <= 1;
  }
  return false;
}

/** 解析最终提交的标签颜色：未选择或格式无效时回退为默认颜色。 */
export function resolveTagColor(value: string): string {
  return isValidTagColor(value) ? value.trim() : DEFAULT_TAG_COLOR;
}

/** 把别名文本（每行一个，或逗号分隔）解析为去空去重的别名数组。 */
export function parseAliases(value: string): string[] {
  const seen = new Set<string>();
  const result: string[] = [];
  for (const raw of value.split(/[\n,]/)) {
    const item = raw.trim();
    if (!item || seen.has(item)) continue;
    seen.add(item);
    result.push(item);
  }
  return result;
}

// ============ Tag category form ============

export interface CategoryFormState {
  name: string;
  parentId: string;
  sort: string;
  description: string;
}

export const EMPTY_CATEGORY_FORM: CategoryFormState = {
  name: "",
  parentId: ROOT_VALUE,
  sort: "0",
  description: "",
};
