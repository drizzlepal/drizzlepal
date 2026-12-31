"use client";

import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import { Button } from "@workspace/ui/components/button";
import type { Tag as TagModel } from "@workspace/domains-tag/domain";
import { useHasResource } from "@/components/permission";
import { TagPicker } from "@workspace/business-ui/components/tag-picker";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import type { TagPickerApi } from "@workspace/business-ui/components/tag-picker";

interface TagMergeDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  source: TagModel | null;
  tree: TreeNodeData[];
  api: TagPickerApi;
  reloadTree: () => Promise<TreeNodeData[]>;
  onTreeChange: (tree: TreeNodeData[]) => void;
  targetId: string;
  onTargetIdChange: (value: string) => void;
  saving: boolean;
  canSubmit: boolean;
  onSave: () => void;
}

export function TagMergeDialog({
  open,
  onOpenChange,
  source,
  tree,
  api,
  reloadTree,
  onTreeChange,
  targetId,
  onTargetIdChange,
  saving,
  canSubmit,
  onSave,
}: TagMergeDialogProps) {
  // 合并最终调用标签更新接口，因此沿用 api.admin.tags.update 资源码；
  // 未授权时只保留取消按钮
  const canWrite = useHasResource("api.admin.tags.update");

  // 目标标签只能选择源标签所属类别下的其他标签，不能选自己
  const sourceCategoryIds = source?.categoryIds ?? [];

  const handleTargetIdChange = (tagIds: string[]) => {
    const next = tagIds[0] ?? "";
    if (source && next === source.id) return;
    onTargetIdChange(next);
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>合并标签</DialogTitle>
          <DialogDescription>
            {source
              ? `把标签「${source.name}」合并到目标标签，源标签将被删除。`
              : "选择要合并的标签。"}
          </DialogDescription>
        </DialogHeader>
        <div className="space-y-2">
          <label className="text-sm font-medium">目标标签</label>
          <TagPicker
            tree={tree}
            onTreeChange={onTreeChange}
            reloadTree={reloadTree}
            value={targetId ? [targetId] : []}
            onChange={handleTargetIdChange}
            api={api}
            categoryIds={sourceCategoryIds.length ? sourceCategoryIds : undefined}
            maxSelect={1}
            hasResource={() => false}
            allowDelete={false}
            showHeaderActions={false}
            placeholder="选择目标标签…"
            defaultExpandAll
          />
        </div>
        <DialogFooter>
          {canWrite ? (
            <DialogFooterActions
              onCancel={() => onOpenChange(false)}
              onSave={onSave}
              saving={saving}
              canSubmit={canSubmit && targetId !== (source?.id ?? "")}
            />
          ) : (
            <Button variant="outline" onClick={() => onOpenChange(false)}>
              取消
            </Button>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
