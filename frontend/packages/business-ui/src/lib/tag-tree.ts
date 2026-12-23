import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";

export const CATEGORY_PREFIX = "cat:";
export const TAG_PREFIX = "tag:";
export const ROOT_VALUE = "";

export interface TagTreeCategoryLike<TTag> {
  id: string;
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
  children: TagTreeCategoryLike<TTag>[];
  tags: TTag[];
}

export interface TagTreeTagLike {
  id: string;
  name: string;
  color?: string | null;
}

export interface TagCategoryTreeNodeLike {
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
  children: TagCategoryTreeNodeLike[];
}

/** 把域标签类别树（含标签）展开为 TreeSelectMultiple 使用的扁平节点数组。 */
export function flattenTagTree<TTag extends TagTreeTagLike>(
  nodes: TagTreeCategoryLike<TTag>[],
  parentId?: string,
): TreeNodeData[] {
  const result: TreeNodeData[] = [];
  for (const node of nodes) {
    result.push({
      id: `${CATEGORY_PREFIX}${node.id}`,
      name: node.name,
      parentId: parentId ? `${CATEGORY_PREFIX}${parentId}` : undefined,
      data: {
        kind: "category",
        sort: node.sort ?? 0,
        description: node.description ?? "",
      },
    });
    result.push(...flattenTagTree(node.children, node.id));
    for (const tag of node.tags) {
      result.push({
        id: `${TAG_PREFIX}${tag.id}`,
        name: tag.name,
        parentId: `${CATEGORY_PREFIX}${node.id}`,
        color: tag.color ?? "",
        data: { kind: "tag" },
      });
    }
  }
  return result;
}

/** 仅扁平化标签类别树（不含标签），适用于后端 /admin/tag-categories/tree 接口。 */
export function flattenTagCategoryTree(
  nodes: TagCategoryTreeNodeLike[],
  parentId?: string,
): TreeNodeData[] {
  const result: TreeNodeData[] = [];
  for (const node of nodes) {
    result.push({
      id: `${CATEGORY_PREFIX}${node.id}`,
      name: node.name,
      parentId: parentId ? `${CATEGORY_PREFIX}${parentId}` : undefined,
      data: {
        kind: "category",
        sort: node.sort ?? 0,
        description: node.description ?? "",
      },
    });
    result.push(...flattenTagCategoryTree(node.children, node.id));
  }
  return result;
}

/** 按允许的根类别 ID 数组裁剪扁平标签树，仅保留这些类别子树及其下标签。 */
export function filterTagTreeByCategoryIds(
  nodes: TreeNodeData[],
  categoryIds?: string[],
): TreeNodeData[] {
  if (!categoryIds?.length) return nodes;
  const categoryNodes = nodes.filter((node) =>
    node.id.startsWith(CATEGORY_PREFIX),
  );
  const existingIds = new Set(categoryNodes.map((node) => node.id));
  const roots = categoryIds
    .map((id) =>
      id.startsWith(CATEGORY_PREFIX) ? id : `${CATEGORY_PREFIX}${id}`,
    )
    .filter((id) => existingIds.has(id));
  if (roots.length === 0) return [];

  const childrenByParentId = new Map<string, string[]>();
  for (const node of categoryNodes) {
    if (!node.parentId?.startsWith(CATEGORY_PREFIX)) continue;
    const siblings = childrenByParentId.get(node.parentId) ?? [];
    siblings.push(node.id);
    childrenByParentId.set(node.parentId, siblings);
  }

  const allowed = new Set<string>();
  const queue = [...roots];
  while (queue.length > 0) {
    const current = queue.shift()!;
    if (allowed.has(current)) continue;
    allowed.add(current);
    queue.push(...(childrenByParentId.get(current) ?? []));
  }

  return nodes.flatMap((node) => {
    if (node.id.startsWith(CATEGORY_PREFIX)) {
      if (!allowed.has(node.id)) return [];
      // 裁剪后的根类别不再暴露已排除的父类别，避免误显示「修改父类别」等操作
      if (node.parentId && !allowed.has(node.parentId)) {
        return [{ ...node, parentId: undefined }];
      }
      return [node];
    }
    return node.parentId && allowed.has(node.parentId) ? [node] : [];
  });
}

/** 收集指定类别及其全部后代类别 ID（不含 cat: 前缀）。 */
export function collectTagCategorySubtreeIds(
  nodes: TreeNodeData[],
  categoryId: string,
): Set<string> {
  const childrenByParentId = new Map<string, string[]>();
  for (const node of nodes) {
    if (!node.id.startsWith(CATEGORY_PREFIX)) continue;
    if (!node.parentId?.startsWith(CATEGORY_PREFIX)) continue;
    const id = node.id.slice(CATEGORY_PREFIX.length);
    const parentId = node.parentId.slice(CATEGORY_PREFIX.length);
    const siblings = childrenByParentId.get(parentId) ?? [];
    siblings.push(id);
    childrenByParentId.set(parentId, siblings);
  }

  const result = new Set<string>();
  const queue = [categoryId];
  while (queue.length > 0) {
    const current = queue.shift()!;
    if (result.has(current)) continue;
    result.add(current);
    queue.push(...(childrenByParentId.get(current) ?? []));
  }
  return result;
}

/** 从扁平标签树中提取类别选项（value 为不带前缀的类别 ID）。 */
export function flattenTagCategoryOptions(
  nodes: TreeNodeData[],
): Array<{ value: string; label: string }> {
  const categoryNodes = nodes.filter((node) =>
    node.id.startsWith(CATEGORY_PREFIX),
  );
  const categoryIds = new Set(categoryNodes.map((node) => node.id));
  const childrenMap = new Map<string, TreeNodeData[]>();
  const roots: TreeNodeData[] = [];

  for (const node of categoryNodes) {
    if (node.parentId && categoryIds.has(node.parentId)) {
      const siblings = childrenMap.get(node.parentId) ?? [];
      siblings.push(node);
      childrenMap.set(node.parentId, siblings);
    } else {
      roots.push(node);
    }
  }

  const options: Array<{ value: string; label: string }> = [];
  const visit = (list: TreeNodeData[], depth: number) => {
    for (const node of list) {
      options.push({
        value: node.id.slice(CATEGORY_PREFIX.length),
        label: `${"　".repeat(depth)}${node.name}`,
      });
      visit(childrenMap.get(node.id) ?? [], depth + 1);
    }
  };
  visit(roots, 0);
  return options;
}