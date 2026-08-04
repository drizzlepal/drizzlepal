"use client";

import { useState, useEffect, useCallback } from "react";
import { DataTable } from "@workspace/ui/components/data-table";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Confirm } from "@workspace/ui/components/confirm";
import { Plus } from "lucide-react";
import {
  fetchRoles,
  fetchPermissions,
  createRole,
  updateRole,
  deleteRole,
} from "@/lib/user-api";
import type { Role, Permission } from "@/lib/models";
import { RoleForm } from "./components/role-form";
import { roleColumns, createRoleRowActions } from "./components/role-table";
import { toast } from "@workspace/ui/lib/sonner";

export default function RolesPage() {
  const [roles, setRoles] = useState<Role[]>([]);
  const [permissions, setPermissions] = useState<Permission[]>([]);
  const [loading, setLoading] = useState(true);
  const [keyword, setKeyword] = useState("");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [total, setTotal] = useState(0);

  // Form state
  const [formOpen, setFormOpen] = useState(false);
  const [editingRole, setEditingRole] = useState<Role | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [formData, setFormData] = useState({
    name: "",
    description: "",
    permissionIds: [] as string[],
  });

  // Permission modal state
  const [permissionModalOpen, setPermissionModalOpen] = useState(false);
  // Delete confirm state
  const [deleteConfirmOpen, setDeleteConfirmOpen] = useState(false);
  const [deletingRole, setDeletingRole] = useState<Role | null>(null);
  const [deleteConfirming, setDeleteConfirming] = useState(false);

  const loadRoles = useCallback(async () => {
    setLoading(true);
    try {
      const response = await fetchRoles({
        keyword: keyword || undefined,
        page,
        pageSize,
      });
      setRoles(response.data);
      setTotal(response.total);
    } catch (error) {
      console.error("Failed to fetch roles:", error);
    } finally {
      setLoading(false);
    }
  }, [keyword, page, pageSize]);

  const loadPermissions = useCallback(async () => {
    try {
      const perms = await fetchPermissions();
      setPermissions(perms);
    } catch (error) {
      console.error("Failed to fetch permissions:", error);
    }
  }, []);

  useEffect(() => {
    loadRoles();
  }, [loadRoles]);

  useEffect(() => {
    loadPermissions();
  }, [loadPermissions]);

  // Form handlers
  const handleCreate = () => {
    setEditingRole(null);
    setFormData({ name: "", description: "", permissionIds: [] });
    setFormOpen(true);
  };

  const handleEdit = (role: Role) => {
    setEditingRole(role);
    setFormData({
      name: role.name,
      description: role.description,
      permissionIds: role.permissionIds ? [...role.permissionIds] : [],
    });
    setFormOpen(true);
  };

  const handleFormSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      if (editingRole) {
        await updateRole(editingRole.id, formData);
        toast.success("角色已更新");
      } else {
        await createRole(formData);
        toast.success("角色已创建");
      }
      await loadRoles();
      setFormOpen(false);
    } catch (error) {
      console.error("Failed to save role:", error);
      toast.error("保存角色失败");
    } finally {
      setSubmitting(false);
    }
  };

  // Delete handlers
  const handleDelete = (role: Role) => {
    setDeletingRole(role);
    setDeleteConfirmOpen(true);
  };

  const handleDeleteConfirm = async () => {
    if (!deletingRole) return;
    setDeleteConfirming(true);
    try {
      await deleteRole(deletingRole.id);
      await loadRoles();
      toast.success("角色已删除");
    } catch (error) {
      console.error("Failed to delete role:", error);
      toast.error("删除角色失败");
    } finally {
      setDeleteConfirming(false);
      setDeleteConfirmOpen(false);
      setDeletingRole(null);
    }
  };

  return (
    <>
      <DataTable
        description="管理系统角色和权限"
        data={roles}
        loading={loading}
        total={total}
        page={page}
        pageSize={pageSize}
        onPageChange={setPage}
        onPageSizeChange={setPageSize}
        onRefresh={loadRoles}
        columns={roleColumns}
        actions={
          <Button onClick={handleCreate}>
            <Plus className="w-4 h-4 mr-1" />
            新建角色
          </Button>
        }
        filters={
          <Input
            placeholder="搜索角色..."
            value={keyword}
            onChange={(e) => {
              setKeyword(e.target.value);
              setPage(1);
            }}
            className="w-52"
          />
        }
        rowActions={createRoleRowActions(handleEdit, handleDelete)}
      />
      <RoleForm
        open={formOpen}
        editingRole={editingRole}
        formData={formData}
        onSubmit={handleFormSubmit}
        onOpenChange={setFormOpen}
        onDataChange={setFormData}
        submitting={submitting}
        permissions={permissions}
        permissionModalOpen={permissionModalOpen}
        onPermissionModalOpenChange={setPermissionModalOpen}
      />

      <Confirm
        open={deleteConfirmOpen}
        onOpenChange={(open) => !open && setDeleteConfirmOpen(false)}
        title="确认删除"
        description={
          deletingRole
            ? `确定要删除角色 "${deletingRole.name}" 吗？此操作无法撤销。`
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
