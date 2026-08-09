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
  createUser,
  deleteUser,
  fetchAllRoles,
  fetchUsers,
  updateUser,
} from "@/lib/admin-api";
import type { AdminRole, AdminUser, UserStatus } from "@/lib/models";

const USER_STATUSES: UserStatus[] = ["ACTIVE", "INACTIVE", "LOCKED", "DELETED"];

interface UserFormState {
  id: string;
  username: string;
  password: string;
  email: string;
  mobile: string;
  status: UserStatus;
  roleIds: string[];
}

const EMPTY_FORM: UserFormState = {
  id: "",
  username: "",
  password: "",
  email: "",
  mobile: "",
  status: "ACTIVE",
  roleIds: [],
};

export default function UsersPage() {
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
  } = usePagedQuery(fetchUsers);

  const [roles, setRoles] = React.useState<AdminRole[]>([]);
  React.useEffect(() => {
    fetchAllRoles()
      .then(setRoles)
      .catch(() => setRoles([]));
  }, []);

  const roleName = React.useMemo(() => {
    const map = new Map<string, string>();
    roles.forEach((role) => map.set(role.id, role.name));
    return (id: string) => map.get(id) ?? id;
  }, [roles]);

  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<AdminUser | null>(null);
  const [saving, setSaving] = React.useState(false);
  const [form, setForm] = React.useState<UserFormState>(EMPTY_FORM);

  const { confirm, ConfirmDialog } = useConfirm();

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setDialogOpen(true);
  };

  const openEdit = (user: AdminUser) => {
    setEditing(user);
    setForm({
      id: user.id,
      username: user.username,
      password: "",
      email: user.email ?? "",
      mobile: user.mobile ?? "",
      status: user.status,
      roleIds: user.roleIds ?? [],
    });
    setDialogOpen(true);
  };

  const handleSave = async () => {
    if (editing) {
      await updateUser(editing.id, {
        email: form.email || null,
        mobile: form.mobile || null,
        status: form.status,
        roleIds: form.roleIds,
      });
      toast.success("用户已更新");
    } else {
      await createUser({
        id: form.id,
        username: form.username,
        password: form.password,
        email: form.email || null,
        mobile: form.mobile || null,
        status: form.status,
        roleIds: form.roleIds,
      });
      toast.success("用户已创建");
    }
    setDialogOpen(false);
    reload();
  };

  const handleDelete = async (user: AdminUser) => {
    const ok = await confirm({
      title: "删除用户",
      description: `确定要删除用户「${user.username}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteUser(user.id);
    toast.success("用户已删除");
    reload();
  };

  const canSubmit = editing
    ? true
    : Boolean(form.id && form.username && form.password);

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <AdminToolbar
        title="用户管理"
        description="管理系统登录账号与角色分配"
        keyword={keyword}
        onKeywordChange={onKeywordChange}
        onCreate={openCreate}
        createLabel="新建用户"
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
            <TableHead>用户编码</TableHead>
            <TableHead>用户名</TableHead>
            <TableHead>邮箱</TableHead>
            <TableHead>手机号</TableHead>
            <TableHead>角色</TableHead>
            <TableHead>状态</TableHead>
            <TableHead className="text-right">操作</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {loading && records.length === 0 ? (
            <TableRow>
              <TableCell colSpan={7} className="text-center text-muted-foreground">
                加载中…
              </TableCell>
            </TableRow>
          ) : records.length === 0 ? (
            <TableRow className="h-full">
              <TableCell colSpan={7} className="h-full p-0">
                <EmptyState
                  icon={<Inbox className="text-muted-foreground" />}
                  title="暂无数据"
                  description="当前没有可展示的用户，试试调整筛选条件或新建。"
                />
              </TableCell>
            </TableRow>
          ) : (
            records.map((user) => (
              <TableRow key={user.id}>
                <TableCell className="font-mono text-[0.8125rem]">{user.id}</TableCell>
                <TableCell className="font-medium">{user.username}</TableCell>
                <TableCell>{user.email || "-"}</TableCell>
                <TableCell>{user.mobile || "-"}</TableCell>
                <TableCell>
                  <div className="flex max-w-64 flex-wrap gap-1">
                    {(user.roleIds ?? []).length === 0 ? (
                      <span className="text-muted-foreground">-</span>
                    ) : (
                      user.roleIds.map((roleId) => (
                        <span
                          key={roleId}
                          className="rounded-full border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground"
                        >
                          {roleName(roleId)}
                        </span>
                      ))
                    )}
                  </div>
                </TableCell>
                <TableCell>
                  <StatusBadge status={user.status} />
                </TableCell>
                <TableCell>
                  <div className="flex items-center justify-end gap-1">
                    <TableRowAction
                      icon={<Pencil />}
                      label="编辑"
                      tooltip="编辑"
                      onClick={() => openEdit(user)}
                    />
                    <TableRowAction
                      icon={<Trash2 />}
                      label="删除"
                      tooltip="删除"
                      className="text-destructive hover:text-destructive"
                      onClick={() => handleDelete(user)}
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
                  onChange={(event) =>
                    setForm((prev) => ({ ...prev, id: event.target.value }))
                  }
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
                  onChange={(event) =>
                    setForm((prev) => ({ ...prev, username: event.target.value }))
                  }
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
                  onChange={(event) =>
                    setForm((prev) => ({ ...prev, password: event.target.value }))
                  }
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
                  onChange={(event) =>
                    setForm((prev) => ({ ...prev, email: event.target.value }))
                  }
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
                  onChange={(event) =>
                    setForm((prev) => ({ ...prev, mobile: event.target.value }))
                  }
                />
              </div>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium">状态</label>
              <Select
                value={form.status}
                onValueChange={(value) =>
                  setForm((prev) => ({ ...prev, status: value as UserStatus }))
                }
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
                onValueChange={(roleIds) =>
                  setForm((prev) => ({ ...prev, roleIds }))
                }
                options={roles.map((role) => ({
                  value: role.id,
                  label: role.name,
                }))}
                placeholder="选择角色…"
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
