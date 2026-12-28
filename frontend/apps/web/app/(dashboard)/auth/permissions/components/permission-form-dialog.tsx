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
import { ResourcePicker } from "./resource-picker";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import type { PermissionFormState } from "./permission-form";
import type { AdminPermission, AdminResource } from "@workspace/domains-auth/domain";

interface PermissionFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: AdminPermission | null;
  form: PermissionFormState;
  onFormChange: (next: PermissionFormState) => void;
  resources: AdminResource[];
  saving: boolean;
  canSubmit: boolean;
  onSave: () => void;
}

export function PermissionFormDialog({
  open,
  onOpenChange,
  editing,
  form,
  onFormChange,
  resources,
  saving,
  canSubmit,
  onSave,
}: PermissionFormDialogProps) {
  const update = <K extends keyof PermissionFormState>(
    key: K,
    value: PermissionFormState[K],
  ) => onFormChange({ ...form, [key]: value });

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑权限" : "新建权限"}</DialogTitle>
          <DialogDescription>
            {editing
              ? `修改权限「${editing.name}」绑定的资源`
              : "创建新的权限"}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="permission-id">
                权限编码
              </label>
              <Input
                id="permission-id"
                placeholder="唯一编码"
                value={form.id}
                disabled={Boolean(editing)}
                onChange={(event) => update("id", event.target.value)}
              />
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="permission-name">
                权限名称
              </label>
              <Input
                id="permission-name"
                placeholder="权限名称"
                value={form.name}
                onChange={(event) => update("name", event.target.value)}
              />
            </div>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">资源</label>
            <ResourcePicker
              resources={resources}
              value={form.resourceIds}
              onChange={(resourceIds) => update("resourceIds", resourceIds)}
              placeholder="选择资源…"
            />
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
