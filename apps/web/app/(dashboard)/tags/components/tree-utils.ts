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
): TreeNode<CategoryTreeData>[] {
  return [
    {
      key: ALL_CATEGORIES,
      data: { id: ALL_CATEGORIES, name: "全部标签", isRoot: true },
      children: toTreeData(tree),
    },
  ];
}
