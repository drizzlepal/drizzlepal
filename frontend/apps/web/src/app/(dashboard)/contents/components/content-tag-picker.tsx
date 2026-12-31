"use client";

import * as React from "react";
import { TagPicker } from "@workspace/business-ui/components/tag-picker";
import { flattenTagTree } from "@workspace/business-ui/lib/tag-tree";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import { useResourceChecker } from "@/components/permission";
import { fetchContentTagTree } from "@/lib/client/apis/content-api";
import { tagPickerApi } from "@/lib/client/apis/tag-picker-api";

const CONTENT_TAG_CATEGORY_IDS = ["cat-content"];

interface ContentTagPickerProps {
  tree: TreeNodeData[];
  onTreeChange: (tree: TreeNodeData[]) => void;
  value: string[];
  onChange: (tagIds: string[]) => void;
}

export function ContentTagPicker({
  tree,
  onTreeChange,
  value,
  onChange,
}: ContentTagPickerProps) {
  const hasResource = useResourceChecker();
  const reloadTree = React.useCallback(async () => {
    const freshTree = await fetchContentTagTree();
    return flattenTagTree(freshTree);
  }, []);

  return (
    <TagPicker
      tree={tree}
      onTreeChange={onTreeChange}
      reloadTree={reloadTree}
      value={value}
      onChange={onChange}
      categoryIds={CONTENT_TAG_CATEGORY_IDS}
      api={tagPickerApi}
      hasResource={hasResource}
      defaultExpandAll
    />
  );
}
