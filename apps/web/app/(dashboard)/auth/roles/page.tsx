"use client";

import * as React from "react";
import { Pencil, Trash2, Inbox } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { EmptyState } from "@workspace/ui/components/empty-state";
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
import { Pagination } from "@workspace/ui/components/pagination";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { useConfirm } from "@workspace/ui/components/confirm";
import { toast } from "@workspace/ui/lib/sonner";
import { AdminToolbar } from "@/components/auth/admin-toolbar";
import { StatusBadge } from "@/components/auth/status-badge";
import { usePagedQuery } from "@/hooks/use-paged-query";
import {
  createRole,
  deleteRole,
  fetchAllPermissions,
  fetchRoles,
  updateRole,
} from "@/lib/admin-api";
import type {
  AdminPermission,
  AdminRole,
  RoleStatus,
} from "@/lib/models";

const ROLE_STATUSES: RoleStatus[] = ["ACTIVE", "INACTIVE", "DELETED"];

interface RoleFormState {
  id: string;
  name: string;
  status: RoleStatus;
  permissionIds: string[];
}

const EMPTY_FORM: RoleFormState = {
  id: "",
  name: "",
  status: "ACTIVE",
  permissionIds: [],
};

export default function RolesPage() {
  const {
    records,
    total,
    page,
    size,
    loading,
    keyword,
    setPage,
    setSize,
    onKeywordChange,
    reload,
  } = usePagedQuery(fetchRoles);

  const [permissions, setPermissions] = React.useState<AdminPermission[]>([]);
  React.useEffect(() => {
    fetchAllPermissions()
      .then(setPermissions)
      .catch(() => setPermissions([]));
  }, []);

  const permissionName = React.useMemo(() => {
    const map = new Map<string, string>();
    permissions.forEach((permission) => map.set(permission.id, permission.name));
    return (id: string) => map.get(id) ?? id;
  }, [permissions]);

  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<AdminRole | null>(null);
  const [saving, setSaving] = React.useState(false);
  const [form, setForm] = React.useState<RoleFormState>(EMPTY_FORM);

  const { confirm, ConfirmDialog } = useConfirm();

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setDialogOpen(true);
  };

  const openEdit = (role: AdminRole) => {
    setEditing(role);
    setForm({
      id: role.id,
      name: role.name,
      status: role.status,
      permissionIds: role.permissionIds ?? [],
    });
    setDialogOpen(true);
  };

  const handleSave = async () => {
    if (editing) {
      await updateRole(editing.id, {
        name: form.name,
        status: form.status,
        permissionIds: form.permissionIds,
      });
      toast.success("角色已更新");
    } else {
      await createRole({
        id: form.id,
        name: form.name,
        status: form.status,
        permissionIds: form.permissionIds,
      });
      toast.success("角色已创建");
    }
    setDialogOpen(false);
    reload();
  };

  const handleDelete = async (role: AdminRole) => {
    const ok = await confirm({
      title: "删除角色",
      description: `确定要删除角色「${role.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteRole(role.id);
    toast.success("角色已删除");
    reload();
  };

  const canSubmit = Boolean(form.id && form.name);

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <AdminToolbar
        title="角色管理"
        description="维护角色及其绑定的权限"
        keyword={keyword}
        onKeywordChange={onKeywordChange}
        onCreate={openCreate}
        createLabel="新建角色"
      />

      <Pagination
        className="shrink-0"
        total={total}
        page={page}
        pageSize={size}
        onPageChange={setPage}
        onPageSizeChange={setSize}
      />

      <div className="min-h-0 flex-1">
        <Table containerClassName="h-full" className={records.length === 0 ? "h-full" : undefined}>
        <TableHeader>
          <TableRow>
            <TableHead>角色编码</TableHead>
            <TableHead>角色名称</TableHead>
            <TableHead>权限</TableHead>
            <TableHead>状态</TableHead>
            <TableHead className="text-right">操作</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {loading && records.length === 0 ? (
            <TableRow>
              <TableCell colSpan={5} className="text-center text-muted-foreground">
                加载中…
              </TableCell>
            </TableRow>
          ) : records.length === 0 ? (
            <TableRow className="h-full">
              <TableCell colSpan={5} className="h-full p-0">
                <EmptyState
                  icon={<Inbox className="text-muted-foreground" />}
                  title="暂无数据"
                  description="当前没有可展示的角色，试试调整筛选条件或新建。"
                />
              </TableCell>
            </TableRow>
          ) : (
            records.map((role) => (
              <TableRow key={role.id}>
                <TableCell className="font-mono text-[0.8125rem]">
                  {role.id}
                </TableCell>
                <TableCell className="font-medium">{role.name}</TableCell>
                <TableCell>
                  <div className="flex max-w-64 flex-wrap gap-1">
                    {(role.permissionIds ?? []).length === 0 ? (
                      <span className="text-muted-foreground">-</span>
                    ) : (
                      role.permissionIds.map((permissionId) => (
                        <span
                          key={permissionId}
                          className="rounded-full border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground"
                        >
                          {permissionName(permissionId)}
                        </span>
                      ))
                    )}
                  </div>
                </TableCell>
                <TableCell>
                  <StatusBadge status={role.status} />
                </TableCell>
                <TableCell>
                  <div className="flex items-center justify-end gap-1">
                    <TableRowAction
                      icon={<Pencil />}
                      label="编辑"
                      tooltip="编辑"
                      onClick={() => openEdit(role)}
                    />
                    <TableRowAction
                      icon={<Trash2 />}
                      label="删除"
                      tooltip="删除"
                      className="text-destructive hover:text-destructive"
                      onClick={() => handleDelete(role)}
                    />
                  </div>
                </TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
        </Table>
      </div>

      <Dialog open={dialogOpen} onOpenChange={setDialogOpen}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>{editing ? "编辑角色" : "新建角色"}</DialogTitle>
            <DialogDescription>
              {editing ? `修改角色「${editing.name}」的权限` : "创建新的角色"}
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
                  onChange={(event) =>
                    setForm((prev) => ({ ...prev, id: event.target.value }))
                  }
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
                  onChange={(event) =>
                    setForm((prev) => ({ ...prev, name: event.target.value }))
                  }
                />
              </div>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium">状态</label>
              <Select
                value={form.status}
                onValueChange={(value) =>
                  setForm((prev) => ({ ...prev, status: value as RoleStatus }))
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
                onValueChange={(permissionIds) =>
                  setForm((prev) => ({ ...prev, permissionIds }))
                }
                options={permissions.map((permission) => ({
                  value: permission.id,
                  label: permission.name,
                }))}
                placeholder="选择权限…"
              />
            </div>
          </div>
          <DialogFooter>
            <Button
              variant="outline"
              onClick={() => setDialogOpen(false)}
              disabled={saving}
            >
              取消
            </Button>
            <Button
              onClick={() => {
                setSaving(true);
                handleSave()
                  .catch((error) => {
                    toast.error("保存失败", {
                      description:
                        error?.response?.data?.message ?? "请稍后重试",
                    });
                  })
                  .finally(() => setSaving(false));
              }}
              disabled={saving || !canSubmit}
            >
              {saving ? "保存中…" : "保存"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <ConfirmDialog />
    </div>
  );
}
