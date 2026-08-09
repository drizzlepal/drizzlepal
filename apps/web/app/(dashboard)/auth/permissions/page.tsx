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
import { usePagedQuery } from "@/hooks/use-paged-query";
import {
  createPermission,
  deletePermission,
  fetchAllResources,
  fetchPermissions,
  updatePermission,
} from "@/lib/admin-api";
import type {
  AdminPermission,
  AdminResource,
} from "@/lib/models";

interface PermissionFormState {
  id: string;
  name: string;
  resourceIds: string[];
}

const EMPTY_FORM: PermissionFormState = {
  id: "",
  name: "",
  resourceIds: [],
};

export default function PermissionsPage() {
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
  } = usePagedQuery(fetchPermissions);

  const [resources, setResources] = React.useState<AdminResource[]>([]);
  React.useEffect(() => {
    fetchAllResources()
      .then(setResources)
      .catch(() => setResources([]));
  }, []);

  const resourceLabel = React.useMemo(() => {
    const map = new Map<string, AdminResource>();
    resources.forEach((resource) => map.set(resource.id, resource));
    return (id: string) => {
      const resource = map.get(id);
      return resource ? `${resource.name} (${resource.type})` : id;
    };
  }, [resources]);

  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<AdminPermission | null>(null);
  const [saving, setSaving] = React.useState(false);
  const [form, setForm] = React.useState<PermissionFormState>(EMPTY_FORM);

  const { confirm, ConfirmDialog } = useConfirm();

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setDialogOpen(true);
  };

  const openEdit = (permission: AdminPermission) => {
    setEditing(permission);
    setForm({
      id: permission.id,
      name: permission.name,
      resourceIds: permission.resourceIds ?? [],
    });
    setDialogOpen(true);
  };

  const handleSave = async () => {
    if (editing) {
      await updatePermission(editing.id, {
        name: form.name,
        resourceIds: form.resourceIds,
      });
      toast.success("权限已更新");
    } else {
      await createPermission({
        id: form.id,
        name: form.name,
        resourceIds: form.resourceIds,
      });
      toast.success("权限已创建");
    }
    setDialogOpen(false);
    reload();
  };

  const handleDelete = async (permission: AdminPermission) => {
    const ok = await confirm({
      title: "删除权限",
      description: `确定要删除权限「${permission.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deletePermission(permission.id);
    toast.success("权限已删除");
    reload();
  };

  const canSubmit = Boolean(form.id && form.name);

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <AdminToolbar
        title="权限管理"
        description="维护权限及其绑定的资源"
        keyword={keyword}
        onKeywordChange={onKeywordChange}
        onCreate={openCreate}
        createLabel="新建权限"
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
            <TableHead>权限编码</TableHead>
            <TableHead>权限名称</TableHead>
            <TableHead>资源</TableHead>
            <TableHead className="text-right">操作</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {loading && records.length === 0 ? (
            <TableRow>
              <TableCell colSpan={4} className="text-center text-muted-foreground">
                加载中…
              </TableCell>
            </TableRow>
          ) : records.length === 0 ? (
            <TableRow className="h-full">
              <TableCell colSpan={4} className="h-full p-0">
                <EmptyState
                  icon={<Inbox className="text-muted-foreground" />}
                  title="暂无数据"
                  description="当前没有可展示的权限，试试调整筛选条件或新建。"
                />
              </TableCell>
            </TableRow>
          ) : (
            records.map((permission) => (
              <TableRow key={permission.id}>
                <TableCell className="font-mono text-[0.8125rem]">
                  {permission.id}
                </TableCell>
                <TableCell className="font-medium">{permission.name}</TableCell>
                <TableCell>
                  <div className="flex max-w-64 flex-wrap gap-1">
                    {(permission.resourceIds ?? []).length === 0 ? (
                      <span className="text-muted-foreground">-</span>
                    ) : (
                      permission.resourceIds.map((resourceId) => (
                        <span
                          key={resourceId}
                          className="rounded-full border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground"
                        >
                          {resourceLabel(resourceId)}
                        </span>
                      ))
                    )}
                  </div>
                </TableCell>
                <TableCell>
                  <div className="flex items-center justify-end gap-1">
                    <TableRowAction
                      icon={<Pencil />}
                      label="编辑"
                      tooltip="编辑"
                      onClick={() => openEdit(permission)}
                    />
                    <TableRowAction
                      icon={<Trash2 />}
                      label="删除"
                      tooltip="删除"
                      className="text-destructive hover:text-destructive"
                      onClick={() => handleDelete(permission)}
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
                  onChange={(event) =>
                    setForm((prev) => ({ ...prev, id: event.target.value }))
                  }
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
                  onChange={(event) =>
                    setForm((prev) => ({ ...prev, name: event.target.value }))
                  }
                />
              </div>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium">资源</label>
              <MultiSelect
                value={form.resourceIds}
                onValueChange={(resourceIds) =>
                  setForm((prev) => ({ ...prev, resourceIds }))
                }
                options={resources.map((resource) => ({
                  value: resource.id,
                  label: `${resource.name} (${resource.type})`,
                }))}
                placeholder="选择资源…"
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
