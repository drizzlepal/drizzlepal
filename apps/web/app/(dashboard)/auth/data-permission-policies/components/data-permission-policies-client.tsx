"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { Pagination } from "@workspace/ui/components/pagination";
import { useConfirm } from "@workspace/ui/components/confirm";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  createDataPermissionPolicy,
  deleteDataPermissionPolicy,
  updateDataPermissionPolicy,
} from "@/lib/data-permission-api";
import type { AdminResource, AdminRole, DataPermissionPolicy } from "@workspace/domains-auth/domain";
import type { Tag, TagCategoryTreeNode } from "@workspace/domains-tag/domain";
import { useHasResource } from "@/components/permission";
import { DataPermissionPoliciesTable } from "./data-permission-policies-table";
import { DataPermissionPolicyFormDialog } from "./data-permission-policy-form-dialog";
import {
  EMPTY_FORM,
  parseScopeValues,
  toFormState,
  type DataPermissionPolicyFormState,
} from "./data-permission-policy-form";

interface Props {
  roles: AdminRole[];
  resources: AdminResource[];
  categories: TagCategoryTreeNode[];
  tags: Tag[];
  initialRecords: DataPermissionPolicy[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
}

export function DataPermissionPoliciesClient({
  roles,
  resources,
  categories,
  tags,
  initialRecords,
  initialTotal,
  initialPage,
  initialSize,
}: Props) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();

  const canCreate = useHasResource("button.admin.data-permission-policies.create");

  const page = initialPage;
  const size = initialSize;

  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<DataPermissionPolicy | null>(null);
  const [saving, setSaving] = React.useState(false);
  const [form, setForm] = React.useState<DataPermissionPolicyFormState>(EMPTY_FORM);

  const { confirm, ConfirmDialog } = useConfirm();

  const updateParams = React.useCallback(
    (patch: Record<string, string | number | null>) => {
      const params = new URLSearchParams();
      const entries: Record<string, string | number | null> = {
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
        router.replace(query ? `${pathname}?${query}` : pathname, { scroll: false });
      });
    },
    [page, pathname, router, size],
  );

  const refresh = React.useCallback(() => {
    startTransition(() => router.refresh());
  }, [router]);

  const roleName = React.useMemo(() => {
    const map = new Map<string, string>();
    roles.forEach((role) => map.set(role.id, role.name));
    return (id: string) => map.get(id) ?? id;
  }, [roles]);

  const resourceName = React.useMemo(() => {
    const map = new Map<string, string>();
    resources.forEach((resource) => map.set(resource.id, resource.name));
    return (id: string) => map.get(id) ?? id;
  }, [resources]);

  const openCreate = React.useCallback(() => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setDialogOpen(true);
  }, []);

  const openEdit = React.useCallback((policy: DataPermissionPolicy) => {
    setEditing(policy);
    setForm(toFormState(policy));
    setDialogOpen(true);
  }, []);

  const handleSave = async () => {
    const payload = {
      roleId: form.roleId,
      resourceId: form.resourceId,
      scopeType: form.scopeType,
      scopeValues: parseScopeValues(form.scopeValuesText),
    };

    if (editing) {
      await updateDataPermissionPolicy(editing.id, payload);
      toast.success("数据权限策略已更新");
    } else {
      await createDataPermissionPolicy({
        id: form.id,
        ...payload,
      });
      toast.success("数据权限策略已创建");
    }

    setDialogOpen(false);
    refresh();
  };

  const handleDelete = async (policy: DataPermissionPolicy) => {
    const ok = await confirm({
      title: "删除数据权限策略",
      description: `确定要删除策略「${policy.id}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteDataPermissionPolicy(policy.id);
    toast.success("数据权限策略已删除");
    refresh();
  };

  const canSubmit = Boolean(form.id && form.roleId && form.resourceId && form.scopeType);

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <AdminToolbar
        title="数据权限策略"
        description="按角色和资源控制数据可见范围"
        keyword=""
        onKeywordChange={() => undefined}
        onCreate={openCreate}
        createLabel="新建策略"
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
        <DataPermissionPoliciesTable
          records={initialRecords}
          loading={isPending}
          roleName={roleName}
          resourceName={resourceName}
          onEdit={openEdit}
          onDelete={(policy) => {
            handleDelete(policy).catch(() => undefined);
          }}
        />
      </div>

      <DataPermissionPolicyFormDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        form={form}
        onFormChange={setForm}
        roles={roles}
        resources={resources}
        categories={categories}
        tags={tags}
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
