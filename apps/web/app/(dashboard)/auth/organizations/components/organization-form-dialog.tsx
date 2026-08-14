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
import { Textarea } from "@workspace/ui/components/textarea";
import { DialogFooterActions } from "@/components/dialog-footer-actions";
import type { Organization } from "@workspace/domains-auth/domain";
import {
  ORGANIZATION_STATUSES,
  ROOT_VALUE,
  STATUS_LABELS,
  type OrganizationFormState,
} from "./organization-form";

interface OrganizationFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: Organization | null;
  form: OrganizationFormState;
  onFormChange: (next: OrganizationFormState) => void;
  parentOptions: Array<{ value: string; label: string }>;
  saving: boolean;
  canSubmit: boolean;
  onSave: () => void;
}

export function OrganizationFormDialog({
  open,
  onOpenChange,
  editing,
  form,
  onFormChange,
  parentOptions,
  saving,
  canSubmit,
  onSave,
}: OrganizationFormDialogProps) {
  const update = <K extends keyof OrganizationFormState>(key: K, value: OrganizationFormState[K]) =>
    onFormChange({ ...form, [key]: value });

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑组织" : "新建组织"}</DialogTitle>
          <DialogDescription>
            {editing ? `修改组织「${editing.name}」` : "创建新的组织节点"}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="organization-id">
                组织编码
              </label>
              <Input
                id="organization-id"
                placeholder="唯一编码"
                value={form.id}
                disabled={Boolean(editing)}
                onChange={(event) => update("id", event.target.value)}
              />
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="organization-name">
                组织名称
              </label>
              <Input
                id="organization-name"
                placeholder="组织名称"
                value={form.name}
                onChange={(event) => update("name", event.target.value)}
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium">上级组织</label>
              <Select value={form.parentId} onValueChange={(value) => update("parentId", value)}>
                <SelectTrigger>
                  <SelectValue placeholder="选择上级组织" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value={ROOT_VALUE}>根组织</SelectItem>
                  {parentOptions.map((option) => (
                    <SelectItem key={option.value} value={option.value}>
                      {option.label}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium">状态</label>
              <Select value={form.status} onValueChange={(value) => update("status", value as OrganizationFormState["status"])}>
                <SelectTrigger>
                  <SelectValue placeholder="选择状态" />
                </SelectTrigger>
                <SelectContent>
                  {ORGANIZATION_STATUSES.map((status) => (
                    <SelectItem key={status} value={status}>
                      {STATUS_LABELS[status]}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="organization-sort">
                排序
              </label>
              <Input
                id="organization-sort"
                type="number"
                min="0"
                value={form.sort}
                onChange={(event) => update("sort", event.target.value)}
              />
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="organization-description">
                描述
              </label>
              <Textarea
                id="organization-description"
                placeholder="补充说明"
                value={form.description}
                onChange={(event) => update("description", event.target.value)}
              />
            </div>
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
