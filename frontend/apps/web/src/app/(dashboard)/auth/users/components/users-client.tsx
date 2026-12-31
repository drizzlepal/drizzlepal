"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { Pagination } from "@workspace/ui/components/pagination";
import { useConfirm } from "@workspace/ui/components/confirm";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  createUser,
  deleteUser,
  updateUser,
  activateUser,
  deactivateUser,
  lockUser,
  unlockUser,
} from "@/lib/client/apis/admin-api";
import type { AdminRole, AdminUser } from "@workspace/domains-auth/domain";
import { useHasResource } from "@/components/permission";
import { UsersTable } from "./users-table";
import { UserFormDialog } from "./user-form-dialog";
import { UserLoginIpDialog } from "./user-login-ip-dialog";
import { EMPTY_FORM, toFormState, type UserFormState } from "./user-form";

interface UsersClientProps {
  roles: AdminRole[];
  initialRecords: AdminUser[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
}

export function UsersClient({
  roles,
  initialRecords,
  initialTotal,
  initialPage,
  initialSize,
  initialKeyword,
}: UsersClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();

  const canCreate = useHasResource("button.admin.users.create");

  const page = initialPage;
  const size = initialSize;
  const keyword = initialKeyword;

  const [keywordInput, setKeywordInput] = React.useState(initialKeyword);
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [loginIpUser, setLoginIpUser] = React.useState<AdminUser | null>(null);
  const [editing, setEditing] = React.useState<AdminUser | null>(null);
  const [saving, setSaving] = React.useState(false);
  const [form, setForm] = React.useState<UserFormState>(EMPTY_FORM);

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

  const roleName = React.useMemo(() => {
    const map = new Map<string, string>();
    roles.forEach((role) => map.set(role.id, role.name));
    return (id: string) => map.get(id) ?? id;
  }, [roles]);

  const openCreate = React.useCallback(() => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setDialogOpen(true);
  }, []);

  const openEdit = React.useCallback((user: AdminUser) => {
    setEditing(user);
    setForm(toFormState(user));
    setDialogOpen(true);
  }, []);

  const handleSave = async () => {
    if (editing) {
      await updateUser(editing.id, {
        email: form.email || null,
        mobile: form.mobile || null,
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
        roleIds: form.roleIds,
      });
      toast.success("用户已创建");
    }
    setDialogOpen(false);
    refresh();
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
    refresh();
  };

  const handleTransition = async (
    user: AdminUser,
    action: "activate" | "deactivate" | "lock" | "unlock",
  ) => {
    const labels = {
      activate: "启用",
      deactivate: "停用",
      lock: "锁定",
      unlock: "解锁",
    } as const;
    const ok = await confirm({
      title: `${labels[action]}用户`,
      description: `确定要${labels[action]}用户「${user.username}」吗？`,
      confirmText: labels[action],
    });
    if (!ok) return;
    const perform = {
      activate: activateUser,
      deactivate: deactivateUser,
      lock: lockUser,
      unlock: unlockUser,
    }[action];
    await perform(user.id);
    toast.success(`用户已${labels[action]}`);
    refresh();
  };

  const canSubmit = editing ? true : Boolean(form.id && form.username && form.password);

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <AdminToolbar
        title="用户管理"
        description="管理系统登录账号与角色分配"
        keyword={keywordInput}
        onKeywordChange={(value) => {
          setKeywordInput(value);
        }}
        onCreate={openCreate}
        createLabel="新建用户"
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
        <UsersTable
          records={initialRecords}
          loading={isPending}
          roleName={roleName}
          onEdit={openEdit}
          onLoginIp={setLoginIpUser}
          onDelete={(user) => {
            handleDelete(user).catch(() => undefined);
          }}
          onTransition={(user, action) => {
            handleTransition(user, action).catch(() => undefined);
          }}
        />
      </div>

      <UserFormDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        form={form}
        onFormChange={setForm}
        roles={roles}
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

      <UserLoginIpDialog
        open={loginIpUser !== null}
        onOpenChange={(open) => {
          if (!open) setLoginIpUser(null);
        }}
        user={loginIpUser}
      />

      <ConfirmDialog />
    </div>
  );
}
