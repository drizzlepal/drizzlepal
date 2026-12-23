"use client";

import * as React from "react";
import { TagPicker } from "@workspace/business-ui/components/tag-picker";
import { flattenTagTree } from "@workspace/business-ui/lib/tag-tree";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import { useResourceChecker } from "@/components/permission";
import { fetchScheduleTagTree } from "@/lib/schedule-api";
import { tagPickerApi } from "@/lib/tag-picker-api";

const SCHEDULE_TAG_CATEGORY_IDS = ["cat-schedule"];

interface ScheduleTagPickerProps {
  tree: TreeNodeData[];
  onTreeChange: (tree: TreeNodeData[]) => void;
  value: string[];
  onChange: (value: string[]) => void;
}

export function ScheduleTagPicker({
  tree,
  onTreeChange,
  value,
  onChange,
}: ScheduleTagPickerProps) {
  const hasResource = useResourceChecker();
  const reloadTree = React.useCallback(async () => {
    const freshTree = await fetchScheduleTagTree();
    return flattenTagTree(freshTree);
  }, []);

  return (
    <TagPicker
      tree={tree}
      onTreeChange={onTreeChange}
      reloadTree={reloadTree}
      value={value}
      onChange={onChange}
      categoryIds={SCHEDULE_TAG_CATEGORY_IDS}
      api={tagPickerApi}
      hasResource={hasResource}
      allowDelete
      showHeaderActions
      categoryActionLabel="子类别"
    />
  );
}
