"use client";

import { Input } from "@workspace/ui/components/input";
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
import { TreeSelect } from "@workspace/ui/components/tree-select";
import type { TreeNode } from "@workspace/ui/components/tree-select";
import { Button } from "@workspace/ui/components/button";
import { X } from "lucide-react";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import {
  RESOURCE_TYPES,
  TYPE_LABELS,
  type ResourceFormState,
} from "./resource-form";
import type { AdminResource } from "@workspace/domains-auth/domain";

interface ResourceFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: AdminResource | null;
  form: ResourceFormState;
  onFormChange: (next: ResourceFormState) => void;
  saving: boolean;
  canSubmit: boolean;
  tagTree: TreeNode[];
  onSave: () => void;
}

export function ResourceFormDialog({
  open,
  onOpenChange,
  editing,
  form,
  onFormChange,
  saving,
  canSubmit,
  tagTree,
  onSave,
}: ResourceFormDialogProps) {
  const update = <K extends keyof ResourceFormState>(
    key: K,
    value: ResourceFormState[K],
  ) => onFormChange({ ...form, [key]: value });

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑资源" : "新建资源"}</DialogTitle>
          <DialogDescription>
            {editing ? `修改资源「${editing.name}」` : "创建新的资源"}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="resource-id">
                资源编码
              </label>
              <Input
                id="resource-id"
                placeholder="唯一编码"
                value={form.id}
                disabled={Boolean(editing)}
                onChange={(event) => update("id", event.target.value)}
              />
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="resource-name">
                资源名称
              </label>
              <Input
                id="resource-name"
                placeholder="资源名称"
                value={form.name}
                onChange={(event) => update("name", event.target.value)}
              />
            </div>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">类型</label>
            <Select
              value={form.type}
              onValueChange={(value) =>
                update("type", value as ResourceFormState["type"])
              }
            >
              <SelectTrigger>
                <SelectValue placeholder="选择类型" />
              </SelectTrigger>
              <SelectContent>
                {RESOURCE_TYPES.map((type) => (
                  <SelectItem key={type} value={type}>
                    {TYPE_LABELS[type]}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
          <div className="flex items-end gap-2">
            <div className="flex-1 space-y-2">
              <label className="text-sm font-medium">标签</label>
              <TreeSelect
                data={tagTree}
                value={form.tagId ? `tag:${form.tagId}` : undefined}
                placeholder={tagTree.length ? "按分类选择标签…" : "暂无可用标签"}
                disabled={!tagTree.length}
                selectable={(node) => node.id.startsWith("tag:")}
                defaultExpandLevel={99}
                onValueChange={(value) => {
                  if (!value || !value.startsWith("tag:")) return;
                  update("tagId", value.slice("tag:".length));
                }}
              />
            </div>
            {form.tagId && (
              <Button
                type="button"
                variant="outline"
                size="icon"
                aria-label="清除标签"
                onClick={() => update("tagId", "")}
              >
                <X />
              </Button>
            )}
          </div>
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
