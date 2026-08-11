import { Button } from "@workspace/ui/components/button";

interface DialogFooterActionsProps {
  onCancel: () => void;
  onSave: () => void;
  saving: boolean;
  canSubmit?: boolean;
  cancelLabel?: string;
  saveLabel?: string;
}

export function DialogFooterActions({
  onCancel,
  onSave,
  saving,
  canSubmit = true,
  cancelLabel = "取消",
  saveLabel = "保存",
}: DialogFooterActionsProps) {
  return (
    <>
      <Button variant="outline" onClick={onCancel} disabled={saving}>
        {cancelLabel}
      </Button>
      <Button onClick={onSave} disabled={saving || !canSubmit}>
        {saving ? "保存中…" : saveLabel}
      </Button>
    </>
  );
}
