"use client";

import * as React from "react";

import { TreeSelectMultiple, type TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import type { Tag, TagCategoryTreeNode } from "@workspace/domains-tag/domain";
import type { DataPermissionScopeType } from "@workspace/domains-auth/domain";

interface Props {
  scopeType: DataPermissionScopeType;
  scopeValuesText: string;
  onScopeValuesTextChange: (value: string) => void;
  categories: TagCategoryTreeNode[];
  tags: Tag[];
}

function flattenCategoryTree(nodes: TagCategoryTreeNode[], parentId?: string): TreeNodeData[] {
  return nodes.flatMap((node) => [
    {
      id: `cat:${node.id}`,
      name: node.name,
      parentId: parentId ? `cat:${parentId}` : undefined,
    },
    ...flattenCategoryTree(node.children, node.id),
  ]);
}

function buildTagTree(categories: TagCategoryTreeNode[], tags: Tag[]): TreeNodeData[] {
  const flatCategories = flattenCategoryTree(categories);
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

export function DataPermissionScopeSelector({
  scopeType,
  scopeValuesText,
  onScopeValuesTextChange,
  categories,
  tags,
}: Props) {
  const selectedValues = React.useMemo(() => parseValues(scopeValuesText), [scopeValuesText]);

  const categoryTree = React.useMemo(() => flattenCategoryTree(categories), [categories]);
  const tagTree = React.useMemo(() => buildTagTree(categories, tags), [categories, tags]);

  if (scopeType === "ALL" || scopeType === "SELF") {
    return (
      <div className="rounded-lg border border-dashed border-border/70 bg-muted/30 px-3 py-2 text-sm text-muted-foreground">
        该策略类型无需配置范围值。
      </div>
    );
  }

  const isCategoryMode = scopeType === "TAG_CATEGORY_ID_WHITELIST" || scopeType === "TAG_CATEGORY_ID_BLACKLIST";

  const value = isCategoryMode
    ? selectedValues.map((id) => `cat:${id}`)
    : selectedValues.map((id) => `tag:${id}`);

  return (
    <TreeSelectMultiple
      data={isCategoryMode ? categoryTree : tagTree}
      value={value}
      onValueChange={(next) => {
        const normalized = next
          .filter((id) => (isCategoryMode ? id.startsWith("cat:") : id.startsWith("tag:")))
          .map((id) => id.slice(4));
        onScopeValuesTextChange(toText(normalized));
      }}
      placeholder={isCategoryMode ? "选择标签分类…" : "选择标签…"}
      getLabel={(node) => node.name}
    />
  );
}
