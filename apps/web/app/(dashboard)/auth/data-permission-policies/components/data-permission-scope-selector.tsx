"use client";

import type { Tag, TagCategoryTreeNode } from "@workspace/domains-tag/domain";
import type { DataPermissionScopeType } from "@workspace/domains-auth/domain";
import { TagTreeSelect } from "@workspace/business-ui/components/tag-tree-select";
import { Textarea } from "@workspace/ui/components/textarea";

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

const TEXT_INPUT_HINTS: Partial<Record<DataPermissionScopeType, string>> = {
  ORGANIZATION_ID_WHITELIST: "每行一个组织 ID（白名单只放行列表内组织的数据）。",
  ORGANIZATION_ID_BLACKLIST: "每行一个组织 ID（黑名单排除列表内组织的数据）。",
  OWNER_ID_WHITELIST: "每行一个用户 ID（白名单只放行列表内所有者的数据）。",
  OWNER_ID_BLACKLIST: "每行一个用户 ID（黑名单排除列表内所有者的数据）。",
  RESOURCE_TYPE_WHITELIST: "每行一个资源类型（如 API、MENU、BUTTON；白名单只放行列表内类型）。",
  RESOURCE_TYPE_BLACKLIST: "每行一个资源类型（如 API、MENU、BUTTON；黑名单排除列表内类型）。",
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

  const textHint = TEXT_INPUT_HINTS[scopeType];
  if (textHint) {
    return (
      <div className="space-y-2">
        <p className="text-xs text-muted-foreground">{textHint}</p>
        <Textarea
          value={scopeValuesText}
          onChange={(event) => onScopeValuesTextChange(event.target.value)}
          placeholder={"每行一个 ID\n例如：\norg-1\norg-2"}
          rows={4}
        />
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
