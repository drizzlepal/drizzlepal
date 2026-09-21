"use client";

import type { Tag, TagCategoryTreeNode } from "@workspace/domains-tag/domain";
import type { DataPermissionScopeType } from "@workspace/domains-auth/domain";
import { TagTreeSelect } from "@workspace/business-ui/components/tag-tree-select";

interface Props {
  scopeType: DataPermissionScopeType;
  scopeValuesText: string;
  onScopeValuesTextChange: (value: string) => void;
  categories: TagCategoryTreeNode[];
  tags: Tag[];
}

const HINT_MAP: Record<string, string> = {
  ALL: "该策略类型无需配置范围值。",
  SELF: "该策略类型无需配置范围值。",
};

export function DataPermissionScopeSelector({
  scopeType,
  scopeValuesText,
  onScopeValuesTextChange,
  categories,
  tags,
}: Props) {
  const hint = HINT_MAP[scopeType];

  if (hint) {
    return (
      <div className="rounded-lg border border-dashed border-border/70 bg-muted/30 px-3 py-2 text-sm text-muted-foreground">
        {hint}
      </div>
    );
  }

  const isCategoryMode =
    scopeType === "TAG_CATEGORY_ID_WHITELIST" ||
    scopeType === "TAG_CATEGORY_ID_BLACKLIST";

  return (
    <TagTreeSelect
      categories={categories}
      tags={tags}
      value={scopeValuesText}
      onValueChange={onScopeValuesTextChange}
      categoryMode={isCategoryMode}
    />
  );
}
