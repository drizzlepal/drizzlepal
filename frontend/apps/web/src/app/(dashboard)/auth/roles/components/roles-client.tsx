"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { Pagination } from "@workspace/ui/components/pagination";
import { useConfirm } from "@workspace/ui/components/confirm";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  createRole,
  deleteRole,
  updateRole,
  activateRole,
  deactivateRole,
} from "@/lib/client/apis/admin-api";
import type { AdminPermission, AdminRole } from "@workspace/domains-auth/domain";
import { useHasResource } from "@/components/permission";
import { RolesTable } from "./roles-table";
import { RoleFormDialog } from "./role-form-dialog";
import { EMPTY_FORM, toFormState, type RoleFormState } from "./role-form";

interface RolesClientProps {
  permissions: AdminPermission[];
  initialRecords: AdminRole[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
}

export function RolesClient({
  permissions,
  initialRecords,
  initialTotal,
  initialPage,
  initialSize,
  initialKeyword,
}: RolesClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();

  const canCreate = useHasResource("button.admin.roles.create");

  const page = initialPage;
  const size = initialSize;
  const keyword = initialKeyword;

  const [keywordInput, setKeywordInput] = React.useState(initialKeyword);
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<AdminRole | null>(null);
  const [saving, setSaving] = React.useState(false);
  const [form, setForm] = React.useState<RoleFormState>(EMPTY_FORM);
  const { confirm, ConfirmDialog } = useConfirm();

  React.useEffect(() => {
    setKeywordInput(keyword);
  }, [keyword]);

  const updateParams = React.useCallback(
    (patch: Record<string, string | number | null>) => {
      const params = new URLSearchParams();
      const entries: Record<string, string | number | null> = {
        keyword: keyword || null,
        page: page === 1 ? null : page,
        size: size === 20 ? null : size,
        ...patch,
      };
      Object.entries(entries).forEach(([key, value]) => {
        if (value === null || value === "" || value === undefined) return;
        if (key === "page" && Number(value) === 1) return;
        if (key === "size" && Number(value) === 20) return;
        params.set(key, String(value));
      });
      const query = params.toString();
      startTransition(() => {
        router.replace(query ? `${pathname}?${query}` : pathname, {
          scroll: false,
        });
      });
    },
    [keyword, page, pathname, router, size],
  );

  React.useEffect(() => {
    const timer = window.setTimeout(() => {
      if (keywordInput !== keyword) {
        updateParams({ keyword: keywordInput || null, page: 1 });
      }
    }, 400);
    return () => window.clearTimeout(timer);
  }, [keyword, keywordInput, updateParams]);

  const refresh = React.useCallback(() => {
    startTransition(() => router.refresh());
  }, [router]);

  const permissionName = React.useMemo(() => {
    const map = new Map<string, string>();
    permissions.forEach((permission) => map.set(permission.id, permission.name));
    return (id: string) => map.get(id) ?? id;
  }, [permissions]);

  const openCreate = React.useCallback(() => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setDialogOpen(true);
  }, []);

  const openEdit = React.useCallback((role: AdminRole) => {
    setEditing(role);
    setForm(toFormState(role));
    setDialogOpen(true);
  }, []);

  const handleSave = async () => {
    if (editing) {
      await updateRole(editing.id, {
        name: form.name,
        permissionIds: form.permissionIds,
      });
      toast.success("角色已更新");
    } else {
      await createRole({
        id: form.id,
        name: form.name,
        permissionIds: form.permissionIds,
      });
      toast.success("角色已创建");
    }
    setDialogOpen(false);
    refresh();
  };

  const handleTransition = async (
    role: AdminRole,
    action: "activate" | "deactivate",
  ) => {
    const labels = {
      activate: "启用",
      deactivate: "停用",
    } as const;
    const ok = await confirm({
      title: `${labels[action]}角色`,
      description: `确定要${labels[action]}角色「${role.name}」吗？`,
      confirmText: labels[action],
    });
    if (!ok) return;
    const perform = {
      activate: activateRole,
      deactivate: deactivateRole,
    }[action];
    await perform(role.id);
    toast.success(`角色已${labels[action]}`);
    refresh();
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
    refresh();
  };

  const canSubmit = Boolean(form.id && form.name);

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <AdminToolbar
        title="角色管理"
        description="维护角色及其绑定的权限"
        keyword={keywordInput}
        onKeywordChange={(value) => {
          setKeywordInput(value);
        }}
        onCreate={openCreate}
        createLabel="新建角色"
        createAccess={canCreate}
      />

      <Pagination
        className="shrink-0"
        total={initialTotal}
        page={page}
        pageSize={size}
        onPageChange={(nextPage) => updateParams({ page: nextPage })}
        onPageSizeChange={(nextSize) => updateParams({ size: nextSize, page: 1 })}
      />

      <div className="min-h-0 flex-1">
        <RolesTable
          records={initialRecords}
          loading={isPending}
          permissionName={permissionName}
          onEdit={openEdit}
          onDelete={(role) => {
            handleDelete(role).catch(() => undefined);
          }}
          onTransition={(role, action) => {
            handleTransition(role, action).catch(() => undefined);
          }}
        />
      </div>

      <RoleFormDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        form={form}
        onFormChange={setForm}
        permissions={permissions}
        saving={saving}
        canSubmit={canSubmit}
        onSave={() => {
          setSaving(true);
          handleSave()
            .catch((error) => {
              toast.error("保存失败", {
                description: getErrorMessage(error, "请稍后重试"),
              });
            })
            .finally(() => setSaving(false));
        }}
      />

      <ConfirmDialog />
    </div>
  );
}
