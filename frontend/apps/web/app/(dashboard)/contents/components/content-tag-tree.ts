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
    });
    result.push(...flattenContentTagTree(node.children, node.id));
    for (const tag of node.tags) {
      result.push({
        id: `tag:${tag.id}`,
        name: tag.name,
        parentId: `${CATEGORY_PREFIX}${node.id}`,
        color: tag.color ?? "",
      });
    }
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
