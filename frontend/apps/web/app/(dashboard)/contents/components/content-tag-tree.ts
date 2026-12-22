import type { ContentTagTreeNode } from "@workspace/domains-content/domain";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";

const CATEGORY_PREFIX = "cat:";

export function flattenContentTagTree(
  nodes: ContentTagTreeNode[],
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
        sort: node.sort,
        description: node.description ?? "",
      },
    });
    result.push(...flattenContentTagTree(node.children, node.id));
    for (const tag of node.tags) {
      result.push({
        id: `tag:${tag.id}`,
        name: tag.name,
        parentId: `${CATEGORY_PREFIX}${node.id}`,
        color: tag.color ?? "",
        data: { kind: "tag" },
      });
    }
  }
  return result;
}

/** 收集指定类别及其全部后代类别 ID（不含 cat: 前缀）。 */
export function collectContentCategorySubtreeIds(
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
export function flattenContentCategoryOptions(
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
