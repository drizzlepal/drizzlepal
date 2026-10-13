/** 标签筛选树的纯函数与类型（服务端/客户端共用，勿加 "use client"）。 */

/** 侧边栏标签树节点：类别嵌套子类别与标签。 */
export interface TagFilterTreeNode {
  id: string;
  name: string;
  children: TagFilterTreeNode[];
  tags: Array<{ id: string; name: string; color?: string | null }>;
}

/** 类别筛选 key（仅用于树节点标识，activeKeys 不存类别）。 */
export function categoryFilterKey(id: string): string {
  return `cat:${id}`;
}

/** 标签筛选 key。 */
export function tagFilterKey(id: string): string {
  return `tag:${id}`;
}

/** 从 filter key 中还原原始 id；非对应前缀返回 null。 */
export function parseFilterKey(key: string, kind: "cat" | "tag"): string | null {
  const prefix = `${kind}:`;
  return key.startsWith(prefix) ? key.slice(prefix.length) : null;
}

/** 收集类别（含全部子孙类别）下的所有标签 key。 */
export function collectDescendantTagKeys(
  tree: TagFilterTreeNode[],
  categoryId: string,
): string[] {
  const result: string[] = [];
  const visit = (nodes: TagFilterTreeNode[]) => {
    for (const node of nodes) {
      if (node.id === categoryId) {
        const collect = (n: TagFilterTreeNode) => {
          for (const tag of n.tags) result.push(tagFilterKey(tag.id));
          for (const child of n.children) collect(child);
        };
        collect(node);
        return true;
      }
      if (visit(node.children)) return true;
    }
    return false;
  };
  visit(tree);
  return result;
}

/** 类别勾选态：由子孙标签是否全选/半选推导。 */
export type CategoryCheckState = "checked" | "indeterminate" | "unchecked";

export function computeCategoryState(
  tree: TagFilterTreeNode[],
  activeSet: ReadonlySet<string>,
  categoryId: string,
): CategoryCheckState {
  const tagKeys = collectDescendantTagKeys(tree, categoryId);
  if (tagKeys.length === 0) return "unchecked";
  const selected = tagKeys.filter((key) => activeSet.has(key)).length;
  if (selected === 0) return "unchecked";
  if (selected === tagKeys.length) return "checked";
  return "indeterminate";
}

/**
 * 点击树节点后的 next activeKeys（只含 `tag:*`）。
 * 点标签：切换该标签；点类别：全选 ⇄ 全不选其子孙标签（半选时视为全选）。
 */
export function toggleFilterKeys(
  tree: TagFilterTreeNode[],
  activeKeys: string[],
  key: string,
): string[] {
  const tagId = parseFilterKey(key, "tag");
  if (tagId) {
    return activeKeys.includes(key)
      ? activeKeys.filter((k) => k !== key)
      : [...activeKeys, key];
  }
  const categoryId = parseFilterKey(key, "cat");
  if (!categoryId) return activeKeys;
  const descendant = collectDescendantTagKeys(tree, categoryId);
  if (descendant.length === 0) return activeKeys;
  const activeSet = new Set(activeKeys);
  const allSelected = descendant.every((k) => activeSet.has(k));
  if (allSelected) {
    return activeKeys.filter((k) => !descendant.includes(k));
  }
  const next = new Set(activeKeys);
  for (const k of descendant) next.add(k);
  return [...next];
}
