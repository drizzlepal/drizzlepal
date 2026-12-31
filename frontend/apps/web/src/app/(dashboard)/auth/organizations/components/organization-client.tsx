"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { Pagination } from "@workspace/ui/components/pagination";
import { useConfirm } from "@workspace/ui/components/confirm";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  createOrganization,
  deleteOrganization,
  updateOrganization,
  activateOrganization,
  deactivateOrganization,
} from "@/lib/client/apis/admin-api";
import type { Organization, OrganizationTreeNode } from "@workspace/domains-auth/domain";
import { useHasResource } from "@/components/permission";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import { OrganizationTree } from "./organization-tree";
import { OrganizationTable } from "./organization-table";
import { OrganizationFormDialog } from "./organization-form-dialog";
import {
  EMPTY_FORM,
  ROOT_VALUE,
  toFormState,
  type OrganizationFormState,
} from "./organization-form";

interface OrganizationClientProps {
  tree: OrganizationTreeNode[];
  initialRecords: Organization[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
  tagTree: TreeNodeData[];
}

export function OrganizationClient({
  tree,
  initialRecords,
  initialTotal,
  initialPage,
  initialSize,
  initialKeyword,
  tagTree,
}: OrganizationClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();

  const canCreate = useHasResource("button.admin.organizations.create");

  const page = initialPage;
  const size = initialSize;
  const keyword = initialKeyword;

  const [keywordInput, setKeywordInput] = React.useState(initialKeyword);
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<Organization | null>(null);
  const [saving, setSaving] = React.useState(false);
  const [form, setForm] = React.useState<OrganizationFormState>(EMPTY_FORM);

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
        router.replace(query ? `${pathname}?${query}` : pathname, { scroll: false });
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

  const parentName = React.useMemo(() => {
    const map = new Map<string, string>();
    const visit = (nodes: OrganizationTreeNode[]) => {
      nodes.forEach((node) => {
        map.set(node.id, node.name);
        visit(node.children);
      });
    };
    visit(tree);
    return (id?: string | null) => (id ? map.get(id) ?? id : "-");
  }, [tree]);

  const parentOptions = React.useMemo(() => {
    const options: Array<{ value: string; label: string }> = [];
    const visit = (nodes: OrganizationTreeNode[], depth = 0) => {
      nodes.forEach((node) => {
        options.push({ value: node.id, label: `${"　".repeat(depth)}${node.name}` });
        visit(node.children, depth + 1);
      });
    };
    visit(tree);
    return options;
  }, [tree]);

  const openCreate = React.useCallback(
    (parentId?: string) => {
      setEditing(null);
      setForm({
        ...EMPTY_FORM,
        parentId: parentId && parentId !== ROOT_VALUE ? parentId : ROOT_VALUE,
      });
      setDialogOpen(true);
    },
    [],
  );

  const openEdit = React.useCallback((organization: Organization) => {
    setEditing(organization);
    setForm(toFormState(organization));
    setDialogOpen(true);
  }, []);

  const handleSave = async () => {
    const payload = {
      name: form.name,
      parentId: form.parentId === ROOT_VALUE ? null : form.parentId,
      sort: Number(form.sort) || 0,
      description: form.description || null,
      tagIds: form.tagIds.length > 0 ? form.tagIds : undefined,
    };

    if (editing) {
      await updateOrganization(editing.id, payload);
      toast.success("组织已更新");
    } else {
      await createOrganization({
        id: form.id,
        ...payload,
      });
      toast.success("组织已创建");
    }

    setDialogOpen(false);
    refresh();
  };

  const handleDelete = async (organization: Organization) => {
    const ok = await confirm({
      title: "删除组织",
      description: `确定要删除组织「${organization.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteOrganization(organization.id);
    toast.success("组织已删除");
    refresh();
  };

  const handleTransition = async (
    organization: Organization,
    action: "activate" | "deactivate",
  ) => {
    const labels = {
      activate: "启用",
      deactivate: "停用",
    } as const;
    const ok = await confirm({
      title: `${labels[action]}组织`,
      description: `确定要${labels[action]}组织「${organization.name}」吗？`,
      confirmText: labels[action],
    });
    if (!ok) return;
    const perform = {
      activate: activateOrganization,
      deactivate: deactivateOrganization,
    }[action];
    await perform(organization.id);
    toast.success(`组织已${labels[action]}`);
    refresh();
  };

  const canSubmit = Boolean(form.id && form.name);

  return (
    <div className="flex h-full min-h-0 gap-4">
      <OrganizationTree
        tree={tree}
        selectedKey={ROOT_VALUE}
        onSelect={() => undefined}
        onCreate={openCreate}
        onEdit={openEdit}
        onDelete={(organization) => {
          handleDelete(organization).catch(() => undefined);
        }}
      />

      <section className="flex min-w-0 flex-1 flex-col gap-4">
        <AdminToolbar
          title="组织管理"
          description="维护组织树与组织层级"
          keyword={keywordInput}
          onKeywordChange={(value) => {
            setKeywordInput(value);
          }}
          onCreate={openCreate}
          createLabel="新建组织"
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
          <OrganizationTable
            records={initialRecords}
            loading={isPending}
            parentName={parentName}
            onEdit={openEdit}
            onDelete={(organization) => {
              handleDelete(organization).catch(() => undefined);
            }}
            onTransition={(organization, action) => {
              handleTransition(organization, action).catch(() => undefined);
            }}
          />
        </div>
      </section>

      <OrganizationFormDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        form={form}
        onFormChange={setForm}
        parentOptions={parentOptions}
        tagTree={tagTree}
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
