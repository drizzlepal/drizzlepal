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
import { ColorPicker } from "@workspace/ui/components/color-picker";
import { Textarea } from "@workspace/ui/components/textarea";
import { DialogFooterActions } from "./dialog-footer-actions";
import { TagCategoryPicker } from "./tag-category-picker";
import type { Tag as TagModel } from "@workspace/domains-tag/domain";
import type { TagFormState } from "@workspace/domains-tag/application";
import { TagCategoryPickerApi } from "./tag-category-picker";

interface TagFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: TagModel | null;
  form: TagFormState;
  onFormChange: (next: TagFormState) => void;
  categoryOptions: Array<{ value: string; label: string }>;
  saving: boolean;
  canSubmit: boolean;
  onSave: () => void;
  /** 资源码判定函数；未授权时只保留取消按钮。默认全部放行。 */
  hasResource?: (resourceId?: string) => boolean;
  /** 标签树（包含类别与标签），用于渲染分类选择器。 */
  tagTree?: TreeNodeData[];
  /** 标签树刷新回调。 */
  reloadTagTree?: () => Promise<TreeNodeData[]>;
  /** 限定可选分类范围的类别 ID 数组。 */
  categoryIds?: string[];
  /** 标签类别管理 API 集合（用于分类选择器的增删改）。 */
  categoryApi?: TagCategoryPickerApi;
}

import { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";

export function TagFormDialog({
  open,
  onOpenChange,
  editing,
  form,
  onFormChange,
  categoryOptions,
  saving,
  canSubmit,
  onSave,
  hasResource = () => true,
  tagTree,
  reloadTagTree,
  categoryIds,
  categoryApi,
}: TagFormDialogProps) {
  const update = <K extends keyof TagFormState>(
    key: K,
    value: TagFormState[K],
  ) => onFormChange({ ...form, [key]: value });

  // 新建走 api.admin.tags.create，编辑走 api.admin.tags.update；未授权时只保留取消按钮
  const canWrite = hasResource(
    editing ? "api.admin.tags.update" : "api.admin.tags.create",
  );

  const showCategoryPicker = Boolean(tagTree && reloadTagTree && categoryApi);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑标签" : "新建标签"}</DialogTitle>
          <DialogDescription>
            {editing
              ? `修改标签「${editing.name}」的信息`
              : "创建新的业务标签并归类"}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="tag-name">
                标签名称
              </label>
              <Input
                id="tag-name"
                placeholder="例如：现场支持"
                value={form.name}
                onChange={(event) => update("name", event.target.value)}
              />
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="tag-slug">
                标识 slug
              </label>
              <Input
                id="tag-slug"
                placeholder="留空由后端按名称生成"
                value={form.slug}
                onChange={(event) => update("slug", event.target.value)}
              />
            </div>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">所属分类</label>
            {showCategoryPicker ? (
              <TagCategoryPicker
                tree={tagTree ?? []}
                onTreeChange={() => {}}
                reloadTree={reloadTagTree ?? (async () => [])}
                value={form.categoryIds}
                onChange={(categoryIds) => update("categoryIds", categoryIds)}
                categoryIds={categoryIds}
                api={categoryApi!}
                hasResource={hasResource}
                allowDelete={false}
                showHeaderActions={false}
                placeholder="按层级选择标签分类…"
                defaultExpandAll={true}
              />
            ) : (
              <select
                multiple
                value={form.categoryIds}
                onChange={(event) =>
                  update(
                    "categoryIds",
                    Array.from(event.target.selectedOptions, (o) => o.value),
                  )
                }
                className="w-full min-h-[100px] px-3 py-2 text-sm border border-input bg-background rounded-md"
              >
                {categoryOptions.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </select>
            )}
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="tag-aliases">
              别名
            </label>
            <Textarea
              id="tag-aliases"
              placeholder="每行一个别名，或使用逗号分隔"
              value={form.aliases}
              onChange={(event) => update("aliases", event.target.value)}
            />
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">颜色</label>
            <ColorPicker
              value={form.color}
              onChange={(color) => update("color", color)}
            />
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="tag-description">
              描述
            </label>
            <Textarea
              id="tag-description"
              placeholder="描述这个标签适用的业务场景"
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
