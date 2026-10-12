"use client";

import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import type { Tag as TagModel } from "@workspace/domains-tag/domain";

interface TagMergeDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  source: TagModel | null;
  candidates: TagModel[];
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
  candidates,
  targetId,
  onTargetIdChange,
  saving,
  canSubmit,
  onSave,
}: TagMergeDialogProps) {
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
          <Select value={targetId} onValueChange={onTargetIdChange}>
            <SelectTrigger>
              <SelectValue placeholder="选择目标标签" />
            </SelectTrigger>
            <SelectContent>
              {candidates.map((tag) => (
                <SelectItem key={tag.id} value={tag.id}>
                  {tag.name}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <DialogFooter>
          <DialogFooterActions
            onCancel={() => onOpenChange(false)}
            onSave={onSave}
            saving={saving}
            canSubmit={canSubmit}
          />
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
