"use client";

import * as React from "react";
import { TreeSelectMultiple, type TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import type { Tag, TagCategoryTreeNode } from "@workspace/domains-tag/domain";

function categoryHasTags(node: TagCategoryTreeNode, tagSet: Set<string>): boolean {
  if (tagSet.has(node.id)) return true;
  return node.children.some((child) => categoryHasTags(child, tagSet));
}

function flattenCategories(
  nodes: TagCategoryTreeNode[],
  tagSet: Set<string>,
  parentId?: string,
  filterEmpty = true,
): TreeNodeData[] {
  return nodes
    .filter((node) => !filterEmpty || categoryHasTags(node, tagSet))
    .flatMap((node) => [
      {
        id: `cat:${node.id}`,
        name: node.name,
        parentId: parentId ? `cat:${parentId}` : undefined,
      },
      ...flattenCategories(node.children, tagSet, node.id, filterEmpty),
    ]);
}

function buildTagTree(
  categories: TagCategoryTreeNode[],
  tags: Tag[],
  tagSet: Set<string>,
): TreeNodeData[] {
  const flatCategories = flattenCategories(categories, tagSet);
  const tagNodes = tags.map<TreeNodeData>((tag) => ({
    id: `tag:${tag.id}`,
    name: tag.name,
    parentId: tag.categoryId ? `cat:${tag.categoryId}` : undefined,
    color: tag.color ?? undefined,
  }));
  return [...flatCategories, ...tagNodes];
}

function parseValues(text: string): string[] {
  return text
    .split(/[\n,]/)
    .map((item) => item.trim())
    .filter(Boolean);
}

function toText(values: string[]): string {
  return values.join("\n");
}

interface TagTreeSelectProps {
  categories: TagCategoryTreeNode[];
  tags: Tag[];
  value: string;
  onValueChange: (value: string) => void;
  placeholder?: string;
  disabled?: boolean;
  className?: string;
  /** When true, selects categories instead of tags */
  categoryMode?: boolean;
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
}: TagTreeSelectProps) {
  const selectedValues = React.useMemo(() => parseValues(value), [value]);

  const tagSet = React.useMemo(
    () => new Set(tags.map((t) => t.categoryId).filter(Boolean) as string[]),
    [tags],
  );

  const categoryTree = React.useMemo(
    () => flattenCategories(categories, tagSet, undefined, false),
    [categories, tagSet],
  );
  const tagTree = React.useMemo(() => buildTagTree(categories, tags, tagSet), [categories, tags, tagSet]);

  const treeValue = categoryMode
    ? selectedValues.map((id) => `cat:${id}`)
    : selectedValues.map((id) => `tag:${id}`);

  return (
    <TreeSelectMultiple
      data={categoryMode ? categoryTree : tagTree}
      value={treeValue}
      onValueChange={(next) => {
        const prefix = categoryMode ? "cat:" : "tag:";
        const normalized = next
          .filter((id) => id.startsWith(prefix))
          .map((id) => id.slice(prefix.length));
        onValueChange(toText(normalized));
      }}
      placeholder={placeholder ?? (categoryMode ? "选择标签分类…" : "选择标签…")}
      disabled={disabled}
      className={className}
      getLabel={(node) => node.name}
    />
  );
}
