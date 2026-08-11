import type { TreeNode } from "@workspace/ui/components/Tree";
import type { TagCategoryTreeNode } from "@/lib/models";

export const ROOT_VALUE = "__root__";
export const ALL_CATEGORIES = "__all__";

export interface CategoryTreeData {
  id: string;
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
  isRoot?: boolean;
}

export function flattenCategoryOptions(
  nodes: TagCategoryTreeNode[],
  depth = 0,
): Array<{ value: string; label: string }> {
  return nodes.flatMap((node) => [
    { value: node.id, label: `${"　".repeat(depth)}${node.name}` },
    ...flattenCategoryOptions(node.children, depth + 1),
  ]);
}

export function flattenCategoryIds(nodes: TagCategoryTreeNode[]): string[] {
  return nodes.flatMap((node) => [
    node.id,
    ...flattenCategoryIds(node.children),
  ]);
}

export function toTreeData(nodes: TagCategoryTreeNode[]): TreeNode<CategoryTreeData>[] {
  return nodes.map((node) => ({
    key: node.id,
    data: {
      id: node.id,
      name: node.name,
      parentId: node.parentId,
      sort: node.sort,
      description: node.description,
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
