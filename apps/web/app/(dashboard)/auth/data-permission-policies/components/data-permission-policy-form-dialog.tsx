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
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import type { AdminResource, AdminRole, DataPermissionPolicy } from "@workspace/domains-auth/domain";
import { DATA_PERMISSION_SCOPE_TYPE_LABELS, DATA_PERMISSION_SCOPE_TYPES } from "@workspace/domains-auth/domain";
import type { Tag, TagCategoryTreeNode } from "@workspace/domains-tag/domain";
import { DataPermissionScopeSelector } from "./data-permission-scope-selector";
import type { DataPermissionPolicyFormState } from "./data-permission-policy-form";

interface Props {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: DataPermissionPolicy | null;
  form: DataPermissionPolicyFormState;
  onFormChange: (next: DataPermissionPolicyFormState) => void;
  roles: AdminRole[];
  resources: AdminResource[];
  categories: TagCategoryTreeNode[];
  tags: Tag[];
  saving: boolean;
  canSubmit: boolean;
  onSave: () => void;
}

export function DataPermissionPolicyFormDialog({
  open,
  onOpenChange,
  editing,
  form,
  onFormChange,
  roles,
  resources,
  categories,
  tags,
  saving,
  canSubmit,
  onSave,
}: Props) {
  const update = <K extends keyof DataPermissionPolicyFormState>(key: K, value: DataPermissionPolicyFormState[K]) =>
    onFormChange({ ...form, [key]: value });

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-xl">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑数据权限策略" : "新建数据权限策略"}</DialogTitle>
          <DialogDescription>
            {editing ? `修改策略「${editing.id}」` : "创建新的数据权限策略"}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="policy-id">
                策略编码
              </label>
              <Input
                id="policy-id"
                placeholder="唯一编码"
                value={form.id}
                disabled={Boolean(editing)}
                onChange={(event) => update("id", event.target.value)}
              />
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium">角色</label>
              <Select value={form.roleId} onValueChange={(value) => update("roleId", value)}>
                <SelectTrigger>
                  <SelectValue placeholder="选择角色" />
                </SelectTrigger>
                <SelectContent>
                  {roles.map((role) => (
                    <SelectItem key={role.id} value={role.id}>
                      {role.name}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium">资源</label>
              <Select value={form.resourceId} onValueChange={(value) => update("resourceId", value)}>
                <SelectTrigger>
                  <SelectValue placeholder="选择资源" />
                </SelectTrigger>
                <SelectContent>
                  {resources.map((resource) => (
                    <SelectItem key={resource.id} value={resource.id}>
                      {resource.name}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium">策略类型</label>
              <Select value={form.scopeType} onValueChange={(value) => update("scopeType", value as DataPermissionPolicyFormState["scopeType"]) }>
                <SelectTrigger>
                  <SelectValue placeholder="选择策略类型" />
                </SelectTrigger>
                <SelectContent>
                  {DATA_PERMISSION_SCOPE_TYPES.map((scopeType) => (
                    <SelectItem key={scopeType} value={scopeType}>
                      {DATA_PERMISSION_SCOPE_TYPE_LABELS[scopeType]}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="policy-scope-values">
              范围值
            </label>
            <DataPermissionScopeSelector
              scopeType={form.scopeType}
              scopeValuesText={form.scopeValuesText}
              onScopeValuesTextChange={(value) => update("scopeValuesText", value)}
              categories={categories}
              tags={tags}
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
