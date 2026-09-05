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
import { MultiSelect } from "@workspace/ui/components/multi-select";
import { AuthStatusBadge as StatusBadge } from "@workspace/business-ui/components/status-badge";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import { ROLE_STATUSES, type RoleFormState } from "./role-form";
import type { AdminPermission, AdminRole } from "@workspace/domains-auth/domain";

interface RoleFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: AdminRole | null;
  form: RoleFormState;
  onFormChange: (next: RoleFormState) => void;
  permissions: AdminPermission[];
  saving: boolean;
  canSubmit: boolean;
  onSave: () => void;
}

export function RoleFormDialog({
  open,
  onOpenChange,
  editing,
  form,
  onFormChange,
  permissions,
  saving,
  canSubmit,
  onSave,
}: RoleFormDialogProps) {
  const update = <K extends keyof RoleFormState>(
    key: K,
    value: RoleFormState[K],
  ) => onFormChange({ ...form, [key]: value });

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑角色" : "新建角色"}</DialogTitle>
          <DialogDescription>
            {editing
              ? `修改角色「${editing.name}」的权限`
              : "创建新的角色"}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="role-id">
                角色编码
              </label>
              <Input
                id="role-id"
                placeholder="唯一编码"
                value={form.id}
                disabled={Boolean(editing)}
                onChange={(event) => update("id", event.target.value)}
              />
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="role-name">
                角色名称
              </label>
              <Input
                id="role-name"
                placeholder="角色名称"
                value={form.name}
                onChange={(event) => update("name", event.target.value)}
              />
            </div>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">状态</label>
            <Select
              value={form.status}
              onValueChange={(value) =>
                update("status", value as RoleFormState["status"])
              }
            >
              <SelectTrigger>
                <SelectValue placeholder="选择状态" />
              </SelectTrigger>
              <SelectContent>
                {ROLE_STATUSES.map((status) => (
                  <SelectItem key={status} value={status}>
                    <StatusBadge status={status} />
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">权限</label>
            <MultiSelect
              value={form.permissionIds}
              onValueChange={(permissionIds) => update("permissionIds", permissionIds)}
              options={permissions.map((permission) => ({
                value: permission.id,
                label: permission.name,
              }))}
              placeholder="选择权限…"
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
