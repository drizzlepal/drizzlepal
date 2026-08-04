import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import type { Permission } from "@/lib/models";
import { TransferSelectModal } from "@/components/transfer-select-modal";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";

interface RoleFormProps {
  open: boolean;
  editingRole: {
    name: string;
    description: string;
    permissionIds: string[];
  } | null;
  formData: {
    name: string;
    description: string;
    permissionIds: string[];
  };
  onSubmit: (e: React.FormEvent) => void;
  onOpenChange: (open: boolean) => void;
  onDataChange: (data: {
    name: string;
    description: string;
    permissionIds: string[];
  }) => void;
  submitting: boolean;
  permissions: Permission[];
  permissionModalOpen: boolean;
  onPermissionModalOpenChange: (open: boolean) => void;
}

export function RoleForm(props: RoleFormProps) {
  const {
    open,
    editingRole,
    formData,
    onSubmit,
    onOpenChange,
    onDataChange,
    submitting,
    permissions,
    permissionModalOpen,
    onPermissionModalOpenChange,
  } = props;

  const permissionItems = permissions.map((p) => ({
    id: p.id,
    name: p.description || p.name,
  }));

  const handlePermissionChange = (values: string[]) => {
    onDataChange({ ...formData, permissionIds: values });
  };

  const selectedPermissions = permissions.filter((p) =>
    formData.permissionIds.includes(p.id),
  );
  const selectedNames = selectedPermissions
    .map((p) => p.description || p.name)
    .join(", ");

  return (
    <>
      <Dialog open={open} onOpenChange={onOpenChange}>
        <DialogContent className="sm:max-w-lg" closeOnOverlayClick={false}>
          <DialogHeader>
            <DialogTitle>
              {editingRole ? "编辑角色" : "新建角色"}
            </DialogTitle>
          </DialogHeader>
          <form onSubmit={onSubmit} className="space-y-4">
            <div>
              <label className="text-sm font-medium mb-1 block">角色名称</label>
              <Input
                value={formData.name}
                onChange={(e) =>
                  onDataChange({ ...formData, name: e.target.value })
                }
                placeholder="请输入角色名称"
                required
              />
            </div>
            <div>
              <label className="text-sm font-medium mb-1 block">描述</label>
              <Input
                value={formData.description}
                onChange={(e) =>
                  onDataChange({ ...formData, description: e.target.value })
                }
                placeholder="请输入描述"
              />
            </div>
            <div>
              <label className="text-sm font-medium mb-2 block">权限</label>
              <Button
                type="button"
                variant="outline"
                onClick={() => onPermissionModalOpenChange(true)}
              >
                {formData.permissionIds.length > 0
                  ? `已选择 ${formData.permissionIds.length} 个权限`
                  : "选择权限"}
              </Button>
              {selectedNames && (
                <p className="text-xs text-muted-foreground mt-1 truncate">
                  {selectedNames}
                </p>
              )}
            </div>
            <div className="flex justify-end gap-2 pt-4">
              <Button
                type="button"
                variant="outline"
                onClick={() => onOpenChange(false)}
              >
                取消
              </Button>
              <Button type="submit" disabled={submitting}>
                {submitting ? "保存中..." : editingRole ? "保存" : "创建"}
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>

      <TransferSelectModal
        open={permissionModalOpen}
        onOpenChange={onPermissionModalOpenChange}
        items={permissionItems}
        selectedValues={formData.permissionIds}
        onChange={handlePermissionChange}
        title="选择权限"
      />
    </>
  );
}
