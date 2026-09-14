"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { Pagination } from "@workspace/ui/components/pagination";
import { useConfirm } from "@workspace/ui/components/confirm";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  createResource,
  deleteResource,
  updateResource,
} from "@/lib/admin-api";
import type { AdminResource } from "@workspace/domains-auth/domain";
import { useHasResource } from "@/components/permission";
import type { TreeNode } from "@workspace/ui/components/tree-select";
import { ResourcesSidebar, type CategoryTreeNode } from "./resources-sidebar";
import { ResourcesTable } from "./resources-table";
import { ResourceFormDialog } from "./resource-form-dialog";
import { EMPTY_FORM, toFormState, type ResourceFormState } from "./resource-form";

interface ResourcesClientProps {
  initialRecords: AdminResource[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
  category: string;
  categoryTree: CategoryTreeNode[];
  counts: Record<string, number>;
  tagTree: TreeNode[];
  tagNames: Record<string, string>;
  tagColors: Record<string, string | null>;
}

export function ResourcesClient({
  initialRecords,
  initialTotal,
  initialPage,
  initialSize,
  initialKeyword,
  category,
  categoryTree,
  counts,
  tagTree,
  tagNames,
  tagColors,
}: ResourcesClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();

  const canCreate = useHasResource("button.admin.resources.create");

  const page = initialPage;
  const size = initialSize;
  const keyword = initialKeyword;

  const [keywordInput, setKeywordInput] = React.useState(initialKeyword);
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<AdminResource | null>(null);
  const [saving, setSaving] = React.useState(false);
  const [form, setForm] = React.useState<ResourceFormState>(EMPTY_FORM);

  const { confirm, ConfirmDialog } = useConfirm();

  React.useEffect(() => {
    setKeywordInput(keyword);
  }, [keyword]);

  const updateParams = React.useCallback(
    (patch: Record<string, string | number | null>) => {
      const params = new URLSearchParams();
      const entries: Record<string, string | number | null> = {
        keyword: keyword || null,
        category: category || null,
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
    [keyword, category, page, pathname, router, size],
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

  const openCreate = React.useCallback(() => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setDialogOpen(true);
  }, []);

  const openEdit = React.useCallback((resource: AdminResource) => {
    setEditing(resource);
    setForm(toFormState(resource));
    setDialogOpen(true);
  }, []);

  const handleSave = async () => {
    if (editing) {
      await updateResource(editing.id, {
        type: form.type,
        name: form.name,
        tagId: form.tagId || null,
      });
      toast.success("资源已更新");
    } else {
      await createResource({
        id: form.id,
        type: form.type,
        name: form.name,
        tagId: form.tagId || null,
      });
      toast.success("资源已创建");
    }
    setDialogOpen(false);
    refresh();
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
    refresh();
  };

  const canSubmit = Boolean(form.id && form.name);

  const handleCategorySelect = React.useCallback(
    (key: string) => {
      if (key === "__all__") {
        updateParams({ category: null, page: 1 });
      } else {
        updateParams({ category: key, page: 1 });
      }
    },
    [updateParams],
  );

  return (
    <div className="flex h-full min-h-0 gap-4">
      <ResourcesSidebar
        categories={categoryTree}
        counts={counts}
        selectedKey={category || "__all__"}
        onSelect={handleCategorySelect}
      />

      <section className="flex min-w-0 flex-1 flex-col gap-4">
        <AdminToolbar
          title="资源管理"
          description="维护 API 与菜单等资源"
          keyword={keywordInput}
          onKeywordChange={(value) => {
            setKeywordInput(value);
          }}
          onCreate={openCreate}
          createLabel="新建资源"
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
<ResourcesTable
          records={initialRecords}
          loading={isPending}
          tagNames={tagNames}
          tagColors={tagColors}
          onEdit={openEdit}
            onDelete={(resource) => {
              handleDelete(resource).catch(() => undefined);
            }}
          />
        </div>
      </section>

      <ResourceFormDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        form={form}
        onFormChange={setForm}
        saving={saving}
        canSubmit={canSubmit}
        tagTree={tagTree}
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
