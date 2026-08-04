import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { ColorPicker } from "@workspace/ui/components/color-picker";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";

interface CategoryFormProps {
  open: boolean;
  editingCategory: {
    name: string;
    slug: string;
    description: string;
    color: string;
  } | null;
  formData: { name: string; slug: string; description: string; color: string };
  onSubmit: (e: React.FormEvent) => void;
  onOpenChange: (open: boolean) => void;
  onDataChange: (data: {
    name: string;
    slug: string;
    description: string;
    color: string;
  }) => void;
  submitting: boolean;
}

export function CategoryForm({
  open,
  editingCategory,
  formData,
  onSubmit,
  onOpenChange,
  onDataChange,
  submitting,
}: CategoryFormProps) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-md" closeOnOverlayClick={false}>
        <DialogHeader>
          <DialogTitle>
            {editingCategory ? "编辑分类" : "新建分类"}
          </DialogTitle>
        </DialogHeader>
        <form onSubmit={onSubmit} className="space-y-4">
          <div>
            <label className="text-sm font-medium mb-1 block">名称</label>
            <Input
              value={formData.name}
              onChange={(e) =>
                onDataChange({ ...formData, name: e.target.value })
              }
              placeholder="请输入分类名称"
              required
            />
          </div>
          <div>
            <label className="text-sm font-medium mb-1 block">Slug</label>
            <Input
              value={formData.slug}
              onChange={(e) =>
                onDataChange({ ...formData, slug: e.target.value })
              }
              placeholder="请输入 slug"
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
            <label className="text-sm font-medium mb-1 block">颜色</label>
            <ColorPicker
              value={formData.color}
              onChange={(color) => onDataChange({ ...formData, color })}
              previewLabel={formData.name || "分类预览"}
            />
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
              {submitting ? "保存中..." : editingCategory ? "保存" : "创建"}
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
