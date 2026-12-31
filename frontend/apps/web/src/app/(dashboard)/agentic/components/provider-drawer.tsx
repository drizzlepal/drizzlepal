"use client";

import * as React from "react";
import { Plus } from "lucide-react";
import {
  Drawer,
  DrawerContent,
  DrawerDescription,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";
import { Button } from "@workspace/ui/components/button";
import { toast } from "@workspace/ui/lib/sonner";
import { useConfirm } from "@workspace/ui/components/confirm";
import { getErrorMessage } from "@workspace/commons/errors";
import { createProvider, deleteProvider, updateProvider } from "@/lib/client/apis/agentic-api";
import {
  EMPTY_PROVIDER_FORM,
  type ProviderFormState,
} from "@workspace/domains-agentic/application";
import type { Provider } from "@workspace/domains-agentic/domain";
import { ProvidersTable } from "./providers-table";
import { ProviderFormDialog } from "./provider-form-dialog";

interface ProviderDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  providers: Provider[];
  onChanged: () => void;
}

export function ProviderDrawer({ open, onOpenChange, providers, onChanged }: ProviderDrawerProps) {
  const [formOpen, setFormOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<Provider | null>(null);
  const [form, setForm] = React.useState<ProviderFormState>(EMPTY_PROVIDER_FORM);
  const [saving, setSaving] = React.useState(false);
  const { confirm, ConfirmDialog } = useConfirm();

  const openCreate = React.useCallback(() => {
    setEditing(null);
    setForm(EMPTY_PROVIDER_FORM);
    setFormOpen(true);
  }, []);

  const openEdit = React.useCallback((provider: Provider) => {
    setEditing(provider);
    setForm({
      name: provider.name,
      baseUrl: provider.baseUrl,
      apiKey: "",
      defaultModel: provider.defaultModel ?? "",
    });
    setFormOpen(true);
  }, []);

  const handleSave = async () => {
    if (editing) {
      await updateProvider(editing.id, {
        name: form.name,
        baseUrl: form.baseUrl,
        defaultModel: form.defaultModel || null,
        ...(form.apiKey ? { apiKey: form.apiKey } : {}),
      });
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
    setFormOpen(false);
    onChanged();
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
    onChanged();
  };

  const canSubmit = Boolean(
    form.name.trim() && form.baseUrl.trim() && (editing || form.apiKey.trim()),
  );

  return (
    <Drawer open={open} onOpenChange={onOpenChange} direction="right">
      <DrawerContent data-testid="provider-drawer" className="w-full sm:max-w-2xl">
        <DrawerHeader className="flex-row items-center justify-between gap-2">
          <div className="space-y-1">
            <DrawerTitle>模型提供商</DrawerTitle>
            <DrawerDescription>配置模型提供商的接入地址与默认模型</DrawerDescription>
          </div>
          <Button onClick={openCreate} data-testid="provider-create-button">
            <Plus />
            新增提供商
          </Button>
        </DrawerHeader>
        <div className="min-h-0 flex-1 overflow-auto px-5 pb-5">
          <ProvidersTable records={providers} loading={false} onEdit={openEdit} onDelete={handleDelete} />
        </div>

        <ProviderFormDialog
          open={formOpen}
          onOpenChange={setFormOpen}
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
      </DrawerContent>
    </Drawer>
  );
}
