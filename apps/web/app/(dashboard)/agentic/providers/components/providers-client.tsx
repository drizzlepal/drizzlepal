"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Pagination } from "@workspace/ui/components/pagination";
import { useConfirm } from "@workspace/ui/components/confirm";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { createProvider, deleteProvider, updateProvider } from "@/lib/agentic-api";
import type { Provider } from "@workspace/domains-agentic/domain";
import {
  EMPTY_PROVIDER_FORM,
  type ProviderFormState,
} from "@workspace/domains-agentic/application";
import { ProvidersTable } from "./providers-table";
import { ProviderFormDialog } from "./provider-form-dialog";

interface ProvidersClientProps {
  initialRecords: Provider[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
}

export function ProvidersClient({
  initialRecords,
  initialTotal,
  initialPage,
  initialSize,
  initialKeyword,
}: ProvidersClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();

  const page = initialPage;
  const size = initialSize;
  const keyword = initialKeyword;

  const [keywordInput, setKeywordInput] = React.useState(initialKeyword);
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [saving, setSaving] = React.useState(false);
  const [editing, setEditing] = React.useState<Provider | null>(null);
  const [form, setForm] = React.useState<ProviderFormState>(EMPTY_PROVIDER_FORM);

  const { confirm, ConfirmDialog } = useConfirm();

  React.useEffect(() => {
    setKeywordInput(keyword);
  }, [keyword]);

  const updateParams = React.useCallback(
    (patch: Record<string, string | number | null>) => {
      const params = new URLSearchParams();
      const entries: Record<string, string | number | null> = {
        page: page === 1 ? null : page,
        size: size === 10 ? null : size,
        keyword: keyword || null,
        ...patch,
      };
      Object.entries(entries).forEach(([key, value]) => {
        if (value === null || value === "" || value === undefined) return;
        if (key === "page" && Number(value) === 1) return;
        if (key === "size" && Number(value) === 10) return;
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

  const openCreate = React.useCallback(() => {
    setEditing(null);
    setForm(EMPTY_PROVIDER_FORM);
    setDialogOpen(true);
  }, []);

  const openEdit = React.useCallback((provider: Provider) => {
    setEditing(provider);
    setForm({
      name: provider.name,
      baseUrl: provider.baseUrl,
      apiKey: "",
      defaultModel: provider.defaultModel ?? "",
    });
    setDialogOpen(true);
  }, []);

  const handleSave = async () => {
    if (editing) {
      const payload = {
        name: form.name,
        baseUrl: form.baseUrl,
        defaultModel: form.defaultModel || null,
        ...(form.apiKey ? { apiKey: form.apiKey } : {}),
      };
      await updateProvider(editing.id, payload);
      toast.success("提供商已更新");
    } else {
      await createProvider({
        name: form.name,
        baseUrl: form.baseUrl,
        apiKey: form.apiKey,
        defaultModel: form.defaultModel || null,
      });
      toast.success("提供商已创建");
    }
    setDialogOpen(false);
    refresh();
  };

  const handleDelete = async (provider: Provider) => {
    const ok = await confirm({
      title: "删除提供商",
      description: `确定要删除提供商「${provider.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteProvider(provider.id);
    toast.success("提供商已删除");
    refresh();
  };

  const canSubmit = Boolean(form.name.trim() && form.baseUrl.trim() && (editing || form.apiKey.trim()));

  return (
    <div className="flex h-full flex-col gap-4 p-4">
      <AdminToolbar
        title="提供商管理"
        description="配置模型提供商的接入地址与默认模型"
        keyword={keywordInput}
        onKeywordChange={setKeywordInput}
        onCreate={openCreate}
        createLabel="新增提供商"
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
        <ProvidersTable
          records={initialRecords}
          loading={isPending}
          onEdit={openEdit}
          onDelete={(provider) => {
            handleDelete(provider).catch(() => undefined);
          }}
        />
      </div>

      <ProviderFormDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        form={form}
        onFormChange={setForm}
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
