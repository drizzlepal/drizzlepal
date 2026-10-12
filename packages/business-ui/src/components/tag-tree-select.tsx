"use client";

import * as React from "react";
import {
  TreeSelectMultiple,
  type TreeNodeData,
} from "@workspace/ui/components/tree-select-multiple";
import type { Tag, TagCategoryTreeNode } from "@workspace/domains-tag/domain";

function hasTags(node: TagCategoryTreeNode, categories: Set<string>): boolean {
  return (
    categories.has(node.id) ||
    node.children.some((child) => hasTags(child, categories))
  );
}
function flatten(
  nodes: TagCategoryTreeNode[],
  categories: Set<string>,
  parentId?: string,
  filterEmpty = true,
): TreeNodeData[] {
  return nodes
    .filter((node) => !filterEmpty || hasTags(node, categories))
    .flatMap((node) => [
      {
        id: `cat:${node.id}`,
        name: node.name,
        parentId: parentId ? `cat:${parentId}` : undefined,
      },
      ...flatten(node.children, categories, node.id, filterEmpty),
    ]);
}
function values(value: string) {
  return value
    .split(/[\n,]/)
    .map((item) => item.trim())
    .filter(Boolean);
}

export function TagTreeSelect({
  categories,
  tags,
  value,
  onValueChange,
  placeholder,
  disabled,
  className,
  categoryMode = false,
}: {
  categories: TagCategoryTreeNode[];
  tags: Tag[];
  value: string;
  onValueChange: (value: string) => void;
  placeholder?: string;
  disabled?: boolean;
  className?: string;
  categoryMode?: boolean;
}) {
  const selected = React.useMemo(() => values(value), [value]);
  const categoryIds = React.useMemo(
    () => new Set(tags.flatMap((tag) => tag.categoryIds)),
    [tags],
  );
  const categoryTree = React.useMemo(
    () => flatten(categories, categoryIds, undefined, false),
    [categories, categoryIds],
  );
  const tagTree = React.useMemo(
    () => [
      ...flatten(categories, categoryIds),
      ...tags.map((tag) => {
        const primaryCategoryId =
          tag.categoryIds.find((id) => categoryIds.has(id)) ?? tag.categoryIds[0];
        return {
          id: `tag:${tag.id}`,
          name: tag.name,
          parentId: primaryCategoryId ? `cat:${primaryCategoryId}` : undefined,
          color: tag.color ?? undefined,
        };
      }),
    ],
    [categories, categoryIds, tags],
  );
  const prefix = categoryMode ? "cat:" : "tag:";
  return (
    <TreeSelectMultiple
      data={categoryMode ? categoryTree : tagTree}
      value={selected.map((id) => `${prefix}${id}`)}
      onValueChange={(next) =>
        onValueChange(
          next
            .filter((id) => id.startsWith(prefix))
            .map((id) => id.slice(prefix.length))
            .join("\n"),
        )
      }
      placeholder={
        placeholder ?? (categoryMode ? "选择标签分类…" : "选择标签…")
      }
      disabled={disabled}
      className={className}
      getLabel={(node) => node.name}
    />
  );
}
