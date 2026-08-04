import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { ColorPicker } from "@workspace/ui/components/color-picker";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";

interface TagFormProps {
  open: boolean;
  editingTag: {
    name: string;
    slug: string;
    categoryId: string;
    color: string;
  } | null;
  formData: { name: string; slug: string; categoryId: string; color: string };
  onSubmit: (e: React.FormEvent) => void;
  onOpenChange: (open: boolean) => void;
  onDataChange: (data: {
    name: string;
    slug: string;
    categoryId: string;
    color: string;
  }) => void;
  submitting: boolean;
  categories: { value: string; label: string }[];
}

export function TagForm({
  open,
  editingTag,
  formData,
  onSubmit,
  onOpenChange,
  onDataChange,
  submitting,
  categories,
}: TagFormProps) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-md" closeOnOverlayClick={false}>
        <DialogHeader>
          <DialogTitle>
            {editingTag ? "编辑标签" : "新建标签"}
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
              placeholder="请输入标签名称"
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
            <label className="text-sm font-medium mb-1 block">类别</label>
            <Select
              value={formData.categoryId}
              onValueChange={(value) =>
                onDataChange({ ...formData, categoryId: value })
              }
            >
              <SelectTrigger>
                <SelectValue placeholder="请选择类别" />
              </SelectTrigger>
              <SelectContent>
                {categories
                  .filter((c) => c.value !== "all")
                  .map((cat) => (
                    <SelectItem key={cat.value} value={cat.value}>
                      {cat.label}
                    </SelectItem>
                  ))}
              </SelectContent>
            </Select>
          </div>
          <div>
            <label className="text-sm font-medium mb-1 block">颜色</label>
            <ColorPicker
              value={formData.color}
              onChange={(color) => onDataChange({ ...formData, color })}
              previewLabel={formData.name || "标签预览"}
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
              {submitting ? "保存中..." : editingTag ? "保存" : "创建"}
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
