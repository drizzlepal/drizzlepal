"use client";

import { useState, useEffect, useCallback } from "react";
import { DataTable } from "@workspace/ui/components/data-table";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Confirm } from "@workspace/ui/components/confirm";
import { Plus } from "lucide-react";
import {
  fetchUsers,
  fetchRoles,
  createUser,
  updateUser,
  deleteUser,
} from "@/lib/user-api";
import type { UserWithRole, Role } from "@/lib/models";
import { DataTableColumn } from "@workspace/ui/components/data-table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { Badge } from "@workspace/ui/components/badge";
import { Pencil, Trash2 } from "lucide-react";
import { TransferSelectModal } from "@/components/transfer-select-modal";
import { toast } from "@workspace/ui/lib/sonner";

const statusMap: Record<string, string> = {
  active: "bg-green-500/10 text-green-700 border-green-500/20",
  inactive: "bg-gray-500/10 text-gray-700 border-gray-500/20",
  suspended: "bg-red-500/10 text-red-700 border-red-500/20",
};

type User = UserWithRole;

const userColumns: DataTableColumn<User>[] = [
  { key: "username", header: "用户名", width: "w-32" },
  { key: "email", header: "邮箱" },
  { key: "roleName", header: "角色", width: "w-24" },
  {
    key: "status",
    header: "状态",
    width: "w-24",
    render: (item) => (
      <Badge variant="outline" className={statusMap[item.status]}>
        {item.status === "active"
          ? "激活"
          : item.status === "inactive"
            ? "停用"
            : "suspended"}
      </Badge>
    ),
  },
];

function createUserRowActions(
  onEdit: (user: User) => void,
  onDelete: (user: User) => void,
) {
  // eslint-disable-next-line react/display-name
  return (item: User) => (
    <div className="flex items-center gap-1">
      <TableRowAction
        icon={<Pencil className="size-3" />}
        label="编辑"
        tooltip="编辑"
        onClick={() => onEdit(item)}
      />
      <TableRowAction
        icon={<Trash2 className="size-3" />}
        label="删除"
        tooltip="删除"
        onClick={() => onDelete(item)}
      />
    </div>
  );
}

interface UserFormData {
  username: string;
  email: string;
  password: string;
  roleIds: string[];
  status: string;
}

function UserForm({
  open,
  isEditing,
  formData,
  onSubmit,
  onOpenChange,
  onDataChange,
  submitting,
  roles,
  roleModalOpen,
  onRoleModalOpenChange,
}: {
  open: boolean;
  isEditing: boolean;
  formData: UserFormData;
  onSubmit: (e: React.FormEvent) => void;
  onOpenChange: (open: boolean) => void;
  onDataChange: (data: UserFormData) => void;
  submitting: boolean;
  roles: Role[];
  roleModalOpen: boolean;
  onRoleModalOpenChange: (open: boolean) => void;
}) {
  if (!open) return null;

  // Role multi-select support
  const handleRoleChange = (values: string[]) => {
    onDataChange({ ...formData, roleIds: values });
  };

  const roleItems = roles.map((r) => ({ id: r.id, name: r.name }));
  const selectedRoles = roles.filter((r) => formData.roleIds.includes(r.id));
  const selectedRoleNames = selectedRoles.map((r) => r.name).join(", ");

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center">
      <div
        className="fixed inset-0 bg-black/10"
        onClick={() => onOpenChange(false)}
      />
      <div className="bg-background rounded-xl p-6 shadow-lg z-10 max-w-md w-full mx-4">
        <h3 className="text-lg font-semibold mb-4">
          {isEditing ? "编辑用户" : "新建用户"}
        </h3>
        <form onSubmit={onSubmit} className="space-y-4">
          <div>
            <label className="text-sm font-medium mb-1 block">用户名</label>
            <Input
              value={formData.username}
              onChange={(e) =>
                onDataChange({ ...formData, username: e.target.value })
              }
              placeholder="请输入用户名"
              required
            />
          </div>
          <div>
            <label className="text-sm font-medium mb-1 block">邮箱</label>
            <Input
              type="email"
              value={formData.email}
              onChange={(e) =>
                onDataChange({ ...formData, email: e.target.value })
              }
              placeholder="请输入邮箱"
              required
            />
          </div>
          <div>
            <label className="text-sm font-medium mb-1 block">
              密码 {isEditing && "(留空保持不变)"}
            </label>
            <Input
              type="password"
              value={formData.password}
              onChange={(e) =>
                onDataChange({ ...formData, password: e.target.value })
              }
              placeholder={isEditing ? "留空保持不变" : "请输入密码"}
              required={!isEditing}
            />
          </div>
          <div>
            <label className="text-sm font-medium mb-1 block">角色</label>
            <Button
              type="button"
              variant="outline"
              onClick={() => onRoleModalOpenChange(true)}
            >
              {formData.roleIds.length > 0
                ? `已选择 ${formData.roleIds.length} 个角色`
                : "选择角色"}
            </Button>
            {selectedRoleNames && (
              <p className="text-xs text-muted-foreground mt-1 truncate">
                {selectedRoleNames}
              </p>
            )}
          </div>
          <div>
            <label className="text-sm font-medium mb-1 block">状态</label>
            <select
              value={formData.status}
              onChange={(e) =>
                onDataChange({ ...formData, status: e.target.value })
              }
              className="flex h-10 w-full items-center justify-between rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring focus:ring-offset-2"
            >
              <option value="active">激活</option>
              <option value="inactive">停用</option>
              <option value="suspended">Suspended</option>
            </select>
          </div>
          <div className="flex justify-end gap-2 pt-4">
            <Button
              type="button"
              variant="outline"
              onClick={() => onOpenChange(false)}
            >
              取消
            </Button>
            <Button type="submit" disabled={submitting}>
              {submitting ? "保存中..." : isEditing ? "保存" : "创建"}
            </Button>
          </div>
          <TransferSelectModal
            open={roleModalOpen}
            onOpenChange={onRoleModalOpenChange}
            items={roleItems}
            selectedValues={formData.roleIds}
            onChange={handleRoleChange}
            title="选择角色"
          />
        </form>
      </div>
    </div>
  );
}

export default function UsersPage() {
  const [users, setUsers] = useState<UserWithRole[]>([]);
  const [roles, setRoles] = useState<Role[]>([]);
  const [loading, setLoading] = useState(true);
  const [keyword, setKeyword] = useState("");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [total, setTotal] = useState(0);

  const [formOpen, setFormOpen] = useState(false);
  const [isEditing, setIsEditing] = useState(false);
  const [editingUser, setEditingUser] = useState<UserWithRole | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [formData, setFormData] = useState<UserFormData>({
    username: "",
    email: "",
    password: "",
    roleIds: [],
    status: "active",
  });

  // role modal state
  const [roleModalOpen, setRoleModalOpen] = useState(false);

  const [deleteConfirmOpen, setDeleteConfirmOpen] = useState(false);
  const [deletingUser, setDeletingUser] = useState<UserWithRole | null>(null);
  const [deleteConfirming, setDeleteConfirming] = useState(false);

  const loadUsers = useCallback(async () => {
    setLoading(true);
    try {
      const response = await fetchUsers({
        keyword: keyword || undefined,
        page,
        pageSize,
      });
      setUsers(response.data);
      setTotal(response.total);
    } catch (error) {
      console.error("Failed to fetch users:", error);
    } finally {
      setLoading(false);
    }
  }, [keyword, page, pageSize]);

  const loadRoles = useCallback(async () => {
    try {
      const response = await fetchRoles({ pageSize: 100 });
      setRoles(response.data);
    } catch (error) {
      console.error("Failed to fetch roles:", error);
    }
  }, []);

  useEffect(() => {
    loadUsers();
  }, [loadUsers]);

  useEffect(() => {
    loadRoles();
  }, [loadRoles]);

  const handleCreate = () => {
    setIsEditing(false);
    setEditingUser(null);
    setFormData({
      username: "",
      email: "",
      password: "",
      roleIds: roles[0] ? [roles[0].id] : [],
      status: "active",
    });
    setFormOpen(true);
  };

  const handleEdit = (user: UserWithRole) => {
    setIsEditing(true);
    setEditingUser(user);
    setFormData({
      username: user.username,
      email: user.email,
      password: "",
      roleIds: user.roleId ? [user.roleId] : [],
      status: user.status,
    });
    setFormOpen(true);
  };

  const handleFormSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      if (isEditing) {
        if (!editingUser) return;

        const updates: Parameters<typeof updateUser>[1] = {
          username: formData.username,
          email: formData.email,
          roleId: formData.roleIds[0] || "",
          status: formData.status as "active" | "inactive" | "suspended",
          ...(formData.password ? { password: formData.password } : {}),
        };
        await updateUser(editingUser.id, updates);
        toast.success("用户已更新");
      } else {
        await createUser({
          username: formData.username,
          email: formData.email,
          password: formData.password,
          roleId: formData.roleIds[0] || "",
          status: formData.status as "active" | "inactive" | "suspended",
        });
        toast.success("用户已创建");
      }
      await loadUsers();
      setFormOpen(false);
      setEditingUser(null);
    } catch (error) {
      console.error("Failed to save user:", error);
      toast.error("保存用户失败");
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = (user: UserWithRole) => {
    setDeletingUser(user);
    setDeleteConfirmOpen(true);
  };

  const handleDeleteConfirm = async () => {
    if (!deletingUser) return;
    setDeleteConfirming(true);
    try {
      await deleteUser(deletingUser.id);
      await loadUsers();
      toast.success("用户已删除");
    } catch (error) {
      console.error("Failed to delete user:", error);
      toast.error("删除用户失败");
    } finally {
      setDeleteConfirming(false);
      setDeleteConfirmOpen(false);
      setDeletingUser(null);
    }
  };

  return (
    <>
      <DataTable
        description="管理系统用户账号"
        data={users}
        loading={loading}
        total={total}
        page={page}
        pageSize={pageSize}
        onPageChange={setPage}
        onPageSizeChange={setPageSize}
        onRefresh={loadUsers}
        columns={userColumns}
        actions={
          <Button onClick={handleCreate}>
            <Plus className="w-4 h-4 mr-1" />
            新建用户
          </Button>
        }
        filters={
          <Input
            placeholder="搜索用户..."
            value={keyword}
            onChange={(e) => {
              setKeyword(e.target.value);
              setPage(1);
            }}
            className="w-52"
          />
        }
        rowActions={createUserRowActions(handleEdit, handleDelete)}
      />

      <UserForm
        open={formOpen}
        isEditing={isEditing}
        formData={formData}
        onSubmit={handleFormSubmit}
        onOpenChange={setFormOpen}
        onDataChange={setFormData}
        submitting={submitting}
        roles={roles}
        roleModalOpen={roleModalOpen}
        onRoleModalOpenChange={setRoleModalOpen}
      />

      <Confirm
        open={deleteConfirmOpen}
        onOpenChange={(open) => !open && setDeleteConfirmOpen(false)}
        title="确认删除"
        description={
          deletingUser
            ? `确定要删除用户 "${deletingUser.username}" 吗？此操作无法撤销。`
            : undefined
        }
        confirmText={deleteConfirming ? "删除中..." : "删除"}
        confirmVariant="destructive"
        onConfirm={handleDeleteConfirm}
        confirmDisabled={deleteConfirming}
      />
    </>
  );
}
