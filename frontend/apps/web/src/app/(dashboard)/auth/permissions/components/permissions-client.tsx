"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { Pagination } from "@workspace/ui/components/pagination";
import { useConfirm } from "@workspace/ui/components/confirm";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  createPermission,
  deletePermission,
  updatePermission,
} from "@/lib/client/apis/admin-api";
import type { AdminPermission, AdminResource } from "@workspace/domains-auth/domain";
import { useHasResource } from "@/components/permission";
import { PermissionsTable } from "./permissions-table";
import { PermissionFormDialog } from "./permission-form-dialog";
import {
  EMPTY_FORM,
  toFormState,
  type PermissionFormState,
} from "./permission-form";

interface PermissionsClientProps {
  resources: AdminResource[];
  initialRecords: AdminPermission[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
}

export function PermissionsClient({
  resources,
  initialRecords,
  initialTotal,
  initialPage,
  initialSize,
  initialKeyword,
}: PermissionsClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();

  const canCreate = useHasResource("button.admin.permissions.create");

  const page = initialPage;
  const size = initialSize;
  const keyword = initialKeyword;

  const [keywordInput, setKeywordInput] = React.useState(initialKeyword);
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<AdminPermission | null>(null);
  const [saving, setSaving] = React.useState(false);
  const [form, setForm] = React.useState<PermissionFormState>(EMPTY_FORM);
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

  const resourceLabel = React.useMemo(() => {
    const map = new Map<string, AdminResource>();
    resources.forEach((resource) => map.set(resource.id, resource));
    return (id: string) => {
      const resource = map.get(id);
      return resource ? `${resource.name} (${resource.type})` : id;
    };
  }, [resources]);

  const openCreate = React.useCallback(() => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setDialogOpen(true);
  }, []);

  const openEdit = React.useCallback((permission: AdminPermission) => {
    setEditing(permission);
    setForm(toFormState(permission));
    setDialogOpen(true);
  }, []);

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
    refresh();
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
    refresh();
  };

  const canSubmit = Boolean(form.id && form.name);

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <AdminToolbar
        title="权限管理"
        description="维护权限及其绑定的资源"
        keyword={keywordInput}
        onKeywordChange={(value) => {
          setKeywordInput(value);
        }}
        onCreate={openCreate}
        createLabel="新建权限"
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
        <PermissionsTable
          records={initialRecords}
          loading={isPending}
          resourceLabel={resourceLabel}
          onEdit={openEdit}
          onDelete={(permission) => {
            handleDelete(permission).catch(() => undefined);
          }}
        />
      </div>

      <PermissionFormDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        form={form}
        onFormChange={setForm}
        resources={resources}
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
