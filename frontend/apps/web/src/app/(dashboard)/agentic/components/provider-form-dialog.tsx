"use client";

import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import type { Provider } from "@workspace/domains-agentic/domain";
import type { ProviderFormState } from "@workspace/domains-agentic/application";

interface ProviderFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: Provider | null;
  form: ProviderFormState;
  onFormChange: (next: ProviderFormState) => void;
  saving: boolean;
  canSubmit: boolean;
  onSave: () => void;
}

export function ProviderFormDialog({
  open,
  onOpenChange,
  editing,
  form,
  onFormChange,
  saving,
  canSubmit,
  onSave,
}: ProviderFormDialogProps) {
  const update = <K extends keyof ProviderFormState>(key: K, value: ProviderFormState[K]) =>
    onFormChange({ ...form, [key]: value });

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent
        className="sm:max-w-lg"
        data-testid={editing ? "provider-edit-dialog" : "provider-create-dialog"}
      >
        <DialogHeader>
          <DialogTitle>{editing ? "编辑提供商" : "新增提供商"}</DialogTitle>
          <DialogDescription>
            {editing ? `修改提供商「${editing.name}」的配置` : "配置一个新的模型提供商接入点"}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="provider-name">
              名称
            </label>
            <Input
              id="provider-name"
              placeholder="例如：openai"
              value={form.name}
              onChange={(event) => update("name", event.target.value)}
            />
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="provider-base-url">
              Base URL
            </label>
            <Input
              id="provider-base-url"
              placeholder="https://api.openai.com/v1"
              value={form.baseUrl}
              onChange={(event) => update("baseUrl", event.target.value)}
            />
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="provider-api-key">
              {editing ? "API Key（留空则不修改）" : "API Key"}
            </label>
            <Input
              id="provider-api-key"
              placeholder="sk-..."
              value={form.apiKey}
              onChange={(event) => update("apiKey", event.target.value)}
            />
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="provider-default-model">
              默认模型
            </label>
            <Input
              id="provider-default-model"
              placeholder="例如：gpt-4o"
              value={form.defaultModel}
              onChange={(event) => update("defaultModel", event.target.value)}
            />
          </div>
        </div>
        <DialogFooter>
          <DialogFooterActions
            onCancel={() => onOpenChange(false)}
            onSave={onSave}
            saving={saving}
            canSubmit={canSubmit}
          />
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
