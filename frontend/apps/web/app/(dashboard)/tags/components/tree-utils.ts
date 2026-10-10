import type { TreeNode } from "@workspace/ui/components/Tree";
import type { TagCategoryTreeNode } from "@workspace/domains-tag/domain";
import {
  ALL_CATEGORIES,
  type CategoryTreeData,
} from "@workspace/domains-tag/domain";

export { ROOT_VALUE, ALL_CATEGORIES } from "@workspace/domains-tag/domain";
export type { CategoryTreeData } from "@workspace/domains-tag/domain";
export {
  flattenCategoryOptions,
  flattenCategoryIds,
} from "@workspace/domains-tag/domain";

export function toTreeData(nodes: TagCategoryTreeNode[]): TreeNode<CategoryTreeData>[] {
  return nodes.map((node) => ({
    key: node.id,
    data: {
      id: node.id,
      name: node.name,
      parentId: node.parentId,
      sort: node.sort,
      description: node.description,
      builtIn: node.builtIn,
    },
    children: toTreeData(node.children),
  }));
}

export function buildCategoryTreeData(
  tree: TagCategoryTreeNode[],
  rootLabel = "全部标签",
): TreeNode<CategoryTreeData>[] {
  return [
    {
      key: ALL_CATEGORIES,
      data: { id: ALL_CATEGORIES, name: rootLabel, isRoot: true },
      children: toTreeData(tree),
    },
  ];
}

/** 在分类树里按 id 查找节点（含子树）。 */
export function findCategoryNode(
  nodes: TagCategoryTreeNode[],
  id: string,
): TagCategoryTreeNode | undefined {
  for (const node of nodes) {
    if (node.id === id) return node;
    const found = findCategoryNode(node.children, id);
    if (found) return found;
  }
  return undefined;
}
