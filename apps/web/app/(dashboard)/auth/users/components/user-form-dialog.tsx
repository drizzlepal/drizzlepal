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
import { USER_STATUSES, type UserFormState } from "./user-form";
import type { AdminRole, AdminUser } from "@workspace/domains-auth/domain";

interface UserFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: AdminUser | null;
  form: UserFormState;
  onFormChange: (next: UserFormState) => void;
  roles: AdminRole[];
  saving: boolean;
  canSubmit: boolean;
  onSave: () => void;
}

export function UserFormDialog({
  open,
  onOpenChange,
  editing,
  form,
  onFormChange,
  roles,
  saving,
  canSubmit,
  onSave,
}: UserFormDialogProps) {
  const update = <K extends keyof UserFormState>(key: K, value: UserFormState[K]) =>
    onFormChange({ ...form, [key]: value });

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑用户" : "新建用户"}</DialogTitle>
          <DialogDescription>
            {editing
              ? `修改用户「${editing.username}」的信息与角色`
              : "创建新的系统登录账号"}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="user-id">
                用户编码
              </label>
              <Input
                id="user-id"
                placeholder="唯一编码"
                value={form.id}
                disabled={Boolean(editing)}
                onChange={(event) => update("id", event.target.value)}
              />
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="user-username">
                用户名
              </label>
              <Input
                id="user-username"
                placeholder="登录用户名"
                value={form.username}
                disabled={Boolean(editing)}
                onChange={(event) => update("username", event.target.value)}
              />
            </div>
          </div>
          {!editing && (
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="user-password">
                密码
              </label>
              <Input
                id="user-password"
                type="password"
                placeholder="初始密码"
                value={form.password}
                onChange={(event) => update("password", event.target.value)}
              />
            </div>
          )}
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="user-email">
                邮箱
              </label>
              <Input
                id="user-email"
                type="email"
                placeholder="user@example.com"
                value={form.email}
                onChange={(event) => update("email", event.target.value)}
              />
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="user-mobile">
                手机号
              </label>
              <Input
                id="user-mobile"
                placeholder="手机号"
                value={form.mobile}
                onChange={(event) => update("mobile", event.target.value)}
              />
            </div>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">状态</label>
            <Select
              value={form.status}
              onValueChange={(value) => update("status", value as UserFormState["status"])}
            >
              <SelectTrigger>
                <SelectValue placeholder="选择状态" />
              </SelectTrigger>
              <SelectContent>
                {USER_STATUSES.map((status) => (
                  <SelectItem key={status} value={status}>
                    <StatusBadge status={status} />
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">角色</label>
            <MultiSelect
              value={form.roleIds}
              onValueChange={(roleIds) => update("roleIds", roleIds)}
              options={roles.map((role) => ({
                value: role.id,
                label: role.name,
              }))}
              placeholder="选择角色…"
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
