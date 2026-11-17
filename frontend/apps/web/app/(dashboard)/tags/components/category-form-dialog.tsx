"use client";

import { Input } from "@workspace/ui/components/input";
import { Button } from "@workspace/ui/components/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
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
import { Textarea } from "@workspace/ui/components/textarea";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import type { TagCategory } from "@workspace/domains-tag/domain";
import { ROOT_VALUE } from "./tree-utils";
import type { CategoryFormState } from "@workspace/domains-tag/application";
import { useHasResource } from "@/components/permission";

interface CategoryFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: TagCategory | null;
  form: CategoryFormState;
  onFormChange: (next: CategoryFormState) => void;
  availableParentOptions: Array<{ value: string; label: string }>;
  saving: boolean;
  canSubmit: boolean;
  onSave: () => void;
  /** 是否允许选择「无上级（根节点）」；限定子树管理时传 false。默认 true。 */
  allowRoot?: boolean;
}

export function CategoryFormDialog({
  open,
  onOpenChange,
  editing,
  form,
  onFormChange,
  availableParentOptions,
  saving,
  canSubmit,
  onSave,
  allowRoot = true,
}: CategoryFormDialogProps) {
  const update = <K extends keyof CategoryFormState>(
    key: K,
    value: CategoryFormState[K],
  ) => onFormChange({ ...form, [key]: value });

  // 新建走 api.admin.tag-categories.create，编辑走 api.admin.tag-categories.update；
  // 未授权时只保留取消按钮
  const canWrite = useHasResource(
    editing
      ? "api.admin.tag-categories.update"
      : "api.admin.tag-categories.create",
  );

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑标签分类" : "新建标签分类"}</DialogTitle>
          <DialogDescription>
            {editing
              ? `修改分类「${editing.name}」的信息`
              : "创建新的标签分类并调整层级关系"}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="tag-category-name">
              分类名称
            </label>
            <Input
              id="tag-category-name"
              placeholder="例如：工作类型"
              value={form.name}
              onChange={(event) => update("name", event.target.value)}
            />
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium">上级分类</label>
              <Select
                value={form.parentId}
                onValueChange={(value) => update("parentId", value)}
              >
                <SelectTrigger>
                  <SelectValue placeholder="选择上级分类" />
                </SelectTrigger>
                <SelectContent>
                  {allowRoot ? (
                    <SelectItem value={ROOT_VALUE}>无上级（根节点）</SelectItem>
                  ) : null}
                  {availableParentOptions.map((option) => (
                    <SelectItem key={option.value} value={option.value}>
                      {option.label}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="tag-category-sort">
                排序
              </label>
              <Input
                id="tag-category-sort"
                type="number"
                inputMode="numeric"
                value={form.sort}
                onChange={(event) => update("sort", event.target.value)}
              />
            </div>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="tag-category-description">
              描述
            </label>
            <Textarea
              id="tag-category-description"
              placeholder="补充说明这个分类的使用场景"
              value={form.description}
              onChange={(event) => update("description", event.target.value)}
            />
          </div>
        </div>
        <DialogFooter>
          {canWrite ? (
            <DialogFooterActions
              onCancel={() => onOpenChange(false)}
              onSave={onSave}
              saving={saving}
              canSubmit={canSubmit}
            />
          ) : (
            <Button variant="outline" onClick={() => onOpenChange(false)}>
              取消
            </Button>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
