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
import { Badge } from "@workspace/ui/components/badge";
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
  createResource,
  deleteResource,
  fetchResources,
  updateResource,
} from "@/lib/admin-api";
import type { AdminResource, AuthResourceType } from "@/lib/models";

const RESOURCE_TYPES: AuthResourceType[] = ["API", "MENU"];

const TYPE_LABELS: Record<AuthResourceType, string> = {
  API: "API",
  MENU: "菜单",
};

interface ResourceFormState {
  id: string;
  type: AuthResourceType;
  name: string;
}

const EMPTY_FORM: ResourceFormState = {
  id: "",
  type: "API",
  name: "",
};

export default function ResourcesPage() {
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
  } = usePagedQuery(fetchResources);

  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<AdminResource | null>(null);
  const [saving, setSaving] = React.useState(false);
  const [form, setForm] = React.useState<ResourceFormState>(EMPTY_FORM);

  const { confirm, ConfirmDialog } = useConfirm();

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setDialogOpen(true);
  };

  const openEdit = (resource: AdminResource) => {
    setEditing(resource);
    setForm({
      id: resource.id,
      type: resource.type,
      name: resource.name,
    });
    setDialogOpen(true);
  };

  const handleSave = async () => {
    if (editing) {
      await updateResource(editing.id, {
        type: form.type,
        name: form.name,
      });
      toast.success("资源已更新");
    } else {
      await createResource({
        id: form.id,
        type: form.type,
        name: form.name,
      });
      toast.success("资源已创建");
    }
    setDialogOpen(false);
    reload();
  };

  const handleDelete = async (resource: AdminResource) => {
    const ok = await confirm({
      title: "删除资源",
      description: `确定要删除资源「${resource.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteResource(resource.id);
    toast.success("资源已删除");
    reload();
  };

  const canSubmit = Boolean(form.id && form.name);

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <AdminToolbar
        title="资源管理"
        description="维护 API 与菜单等资源"
        keyword={keyword}
        onKeywordChange={onKeywordChange}
        onCreate={openCreate}
        createLabel="新建资源"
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
            <TableHead>资源编码</TableHead>
            <TableHead>资源名称</TableHead>
            <TableHead>类型</TableHead>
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
                  description="当前没有可展示的资源，试试调整筛选条件或新建。"
                />
              </TableCell>
            </TableRow>
          ) : (
            records.map((resource) => (
              <TableRow key={resource.id}>
                <TableCell className="font-mono text-[0.8125rem]">
                  {resource.id}
                </TableCell>
                <TableCell className="font-medium">{resource.name}</TableCell>
                <TableCell>
                  <Badge variant={resource.type === "API" ? "default" : "secondary"}>
                    {TYPE_LABELS[resource.type]}
                  </Badge>
                </TableCell>
                <TableCell>
                  <div className="flex items-center justify-end gap-1">
                    <TableRowAction
                      icon={<Pencil />}
                      label="编辑"
                      tooltip="编辑"
                      onClick={() => openEdit(resource)}
                    />
                    <TableRowAction
                      icon={<Trash2 />}
                      label="删除"
                      tooltip="删除"
                      className="text-destructive hover:text-destructive"
                      onClick={() => handleDelete(resource)}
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
                  onChange={(event) =>
                    setForm((prev) => ({ ...prev, id: event.target.value }))
                  }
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
                  onChange={(event) =>
                    setForm((prev) => ({ ...prev, name: event.target.value }))
                  }
                />
              </div>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium">类型</label>
              <Select
                value={form.type}
                onValueChange={(value) =>
                  setForm((prev) => ({ ...prev, type: value as AuthResourceType }))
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
