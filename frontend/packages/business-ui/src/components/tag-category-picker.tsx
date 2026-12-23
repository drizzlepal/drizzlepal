"use client";

import * as React from "react";
import { FolderPlus, Pencil, Plus, Trash2 } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { Button } from "@workspace/ui/components/button";
import { useConfirm } from "@workspace/ui/components/confirm";
import {
  TreeSelectMultiple,
  type TreeNodeData,
} from "@workspace/ui/components/tree-select-multiple";
import {
  EMPTY_CATEGORY_FORM,
  type CategoryFormState,
  type CreateTagCategoryPayload,
  type UpdateTagCategoryPayload,
} from "@workspace/domains-tag/application";
import type { TagCategory } from "@workspace/domains-tag/domain";
import {
  CATEGORY_PREFIX,
  collectTagCategorySubtreeIds,
  flattenTagCategoryOptions,
  ROOT_VALUE,
} from "../lib/tag-tree";
import { CategoryFormDialog } from "./category-form-dialog";

export interface TagCategoryPickerApi {
  createTagCategory: (
    payload: CreateTagCategoryPayload,
  ) => Promise<TagCategory>;
  updateTagCategory: (
    id: string,
    payload: UpdateTagCategoryPayload,
  ) => Promise<TagCategory>;
  deleteTagCategory: (id: string) => Promise<void>;
}

export interface TagCategoryPickerProps {
  /** 外部传入的完整扁平标签树（仅类别部分）。 */
  tree: TreeNodeData[];
  /** 树刷新后的回写回调。 */
  onTreeChange: (tree: TreeNodeData[]) => void;
  /** 增删改后重新加载标签树。 */
  reloadTree: () => Promise<TreeNodeData[]>;
  value: string[];
  onChange: (categoryIds: string[]) => void;
  /** 外部传入的限定根类别 ID 数组；仅展示/管理这些类别子树下的内容。 */
  categoryIds?: string[];
  /** 标签类别管理 API 集合。 */
  api: TagCategoryPickerApi;
  /** 资源码判定函数，默认全部放行。 */
  hasResource?: (resourceId?: string) => boolean;
  /** 是否允许删除类别。 */
  allowDelete?: boolean;
  /** 是否渲染顶部标题与快捷新建按钮。 */
  showHeaderActions?: boolean;
  headerLabel?: string;
  categoryActionLabel?: string;
  placeholder?: string;
  loading?: boolean;
  defaultExpandAll?: boolean;
  /** 是否允许选择「无上级（根节点）」。 */
  allowRoot?: boolean;
}

function resolveErrorMessage(error: unknown, fallback: string): string {
  if (
    error &&
    typeof error === "object" &&
    "message" in error &&
    typeof (error as { message?: unknown }).message === "string" &&
    (error as { message: string }).message
  ) {
    return (error as { message: string }).message;
  }
  return fallback;
}

export function TagCategoryPicker({
  tree,
  onTreeChange,
  reloadTree,
  value,
  onChange,
  categoryIds,
  api,
  hasResource = () => true,
  allowDelete = false,
  showHeaderActions = false,
  headerLabel = "标签分类",
  categoryActionLabel = "标签类别",
  placeholder = "按层级选择标签分类…",
  loading = false,
  defaultExpandAll = true,
  allowRoot = true,
}: TagCategoryPickerProps) {
  const { confirm, ConfirmDialog } = useConfirm();

  const [categoryDialogOpen, setCategoryDialogOpen] = React.useState(false);
  const [categorySaving, setCategorySaving] = React.useState(false);
  const [editingCategory, setEditingCategory] =
    React.useState<TagCategory | null>(null);
  const [categoryForm, setCategoryForm] = React.useState<CategoryFormState>(
    EMPTY_CATEGORY_FORM,
  );

  const scopedTree = React.useMemo(
    () => {
      // 只保留类别节点
      return tree.filter((node) => node.id.startsWith(CATEGORY_PREFIX));
    },
    [tree],
  );

  const scopedTreeWithFilter = React.useMemo(
    () => {
      if (!categoryIds || categoryIds.length === 0) return scopedTree;
      // 只保留指定根类别及其子树
      const allowedRoots = new Set(
        categoryIds.map((id) => `${CATEGORY_PREFIX}${id}`),
      );
      return scopedTree.filter((node) => {
        // 检查节点是否在允许的根类别下
        let current: TreeNodeData = node;
        while (true) {
          if (allowedRoots.has(current.id)) return true;
          if (!current.parentId) return false;
          const parent = scopedTree.find((n) => n.id === current.parentId);
          if (!parent) return false;
          current = parent;
        }
      });
    },
    [scopedTree, categoryIds],
  );

  const categoryOptions = React.useMemo(
    () => flattenTagCategoryOptions(scopedTreeWithFilter),
    [scopedTreeWithFilter],
  );

  const availableParentOptions = React.useMemo(() => {
    if (!editingCategory) return categoryOptions;
    const excluded = collectTagCategorySubtreeIds(
      scopedTreeWithFilter,
      editingCategory.id,
    );
    return categoryOptions.filter((option) => !excluded.has(option.value));
  }, [categoryOptions, editingCategory, scopedTreeWithFilter]);

  const reload = React.useCallback(async () => {
    const freshTree = await reloadTree();
    onTreeChange(freshTree);
  }, [onTreeChange, reloadTree]);

  const openCreateCategory = React.useCallback((parentId: string) => {
    setEditingCategory(null);
    setCategoryForm({
      ...EMPTY_CATEGORY_FORM,
      parentId,
    });
    setCategoryDialogOpen(true);
  }, []);

  const openEditCategory = React.useCallback((node: TreeNodeData) => {
    const id = node.id.slice(CATEGORY_PREFIX.length);
    const parentId = node.parentId?.startsWith(CATEGORY_PREFIX)
      ? node.parentId.slice(CATEGORY_PREFIX.length)
      : null;
    const data = node.data ?? {};
    const sort =
      typeof data.sort === "number" ? data.sort : Number(data.sort) || 0;
    const description =
      typeof data.description === "string" ? data.description : "";
    setEditingCategory({ id, name: node.name, parentId, sort, description });
    setCategoryForm({
      name: node.name,
      parentId: parentId ?? "",
      sort: String(sort),
      description,
    });
    setCategoryDialogOpen(true);
  }, []);

  const handleSaveCategory = async () => {
    const payload = {
      name: categoryForm.name,
      parentId: categoryForm.parentId === ROOT_VALUE ? null : categoryForm.parentId,
      sort: Number(categoryForm.sort) || 0,
      description: categoryForm.description || null,
    };
    if (editingCategory) {
      await api.updateTagCategory(editingCategory.id, payload);
      toast.success("标签类别已更新");
    } else {
      await api.createTagCategory(payload);
      toast.success("标签类别已创建");
    }
    setCategoryDialogOpen(false);
    await reload();
  };

  const handleDeleteCategory = async (categoryId: string) => {
    const ok = await confirm({
      title: "删除标签类别",
      description: "确定要删除该标签类别吗？其下子类别与标签将一并移除，此操作无法撤销。",
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await api.deleteTagCategory(categoryId);
    toast.success("标签类别已删除");
    await reload();
  };

  const canSubmitCategory = Boolean(categoryForm.name.trim());

  const picker = (
    <TreeSelectMultiple
      data={scopedTreeWithFilter}
      value={value.map((id) => `${CATEGORY_PREFIX}${id}`)}
      onValueChange={(next) =>
        onChange(
          next
            .filter((id) => id.startsWith(CATEGORY_PREFIX))
            .map((id) => id.slice(CATEGORY_PREFIX.length)),
        )
      }
      placeholder={
        scopedTreeWithFilter.length
          ? placeholder
          : loading
            ? "加载中…"
            : "暂无可用标签分类"
      }
      disabled={!scopedTreeWithFilter.length}
      defaultExpandAll={defaultExpandAll}
      renderNodeActions={(node) => {
        if (!node.id.startsWith(CATEGORY_PREFIX)) return null;
        const categoryId = node.id.slice(CATEGORY_PREFIX.length);

        return (
          <>
            {hasResource("button.admin.tag-categories.update") ? (
              <button
                type="button"
                title="修改标签类别"
                aria-label={`修改标签类别「${node.name}」`}
                className="inline-flex size-5 items-center justify-center rounded text-muted-foreground opacity-70 transition-opacity hover:bg-accent hover:text-foreground hover:opacity-100"
                onClick={(event) => {
                  event.stopPropagation();
                  openEditCategory(node);
                }}
              >
                <Pencil className="size-3.5" />
              </button>
            ) : null}
            {allowDelete &&
            node.parentId &&
            hasResource("button.admin.tag-categories.delete") ? (
              <button
                type="button"
                title="删除标签类别"
                aria-label={`删除标签类别「${node.name}」`}
                className="inline-flex size-5 items-center justify-center rounded text-muted-foreground opacity-70 transition-opacity hover:bg-accent hover:text-destructive hover:opacity-100"
                onClick={(event) => {
                  event.stopPropagation();
                  void handleDeleteCategory(categoryId).catch((error) => {
                    toast.error("删除标签类别失败", {
                      description: resolveErrorMessage(error, "请稍后重试"),
                    });
                  });
                }}
              >
                <Trash2 className="size-3.5" />
              </button>
            ) : null}
            {hasResource("button.admin.tag-categories.create") ? (
              <button
                type="button"
                title="新建子类别"
                aria-label={`在「${node.name}」下新建子类别`}
                className="inline-flex size-5 items-center justify-center rounded text-muted-foreground opacity-70 transition-opacity hover:bg-accent hover:text-foreground hover:opacity-100"
                onClick={(event) => {
                  event.stopPropagation();
                  openCreateCategory(categoryId);
                }}
              >
                <FolderPlus className="size-3.5" />
              </button>
            ) : null}
          </>
        );
      }}
    />
  );

  return (
    <div className={showHeaderActions ? "space-y-2" : undefined}>
      {showHeaderActions ? (
        <div className="flex items-center justify-between">
          <label className="text-sm font-medium">{headerLabel}</label>
          <div className="flex items-center gap-1">
            {hasResource("button.admin.tag-categories.create") ? (
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="h-7 px-2 text-xs"
                onClick={() => {
                  const rootCategory = scopedTreeWithFilter.find(
                    (node) =>
                      node.id.startsWith(CATEGORY_PREFIX) && !node.parentId,
                  );
                  if (!rootCategory) {
                    toast.error("暂无可用标签类别，请先在标签管理中创建");
                    return;
                  }
                  openCreateCategory(
                    rootCategory.id.slice(CATEGORY_PREFIX.length),
                  );
                }}
              >
                <Plus className="size-3.5" />
                {categoryActionLabel}
              </Button>
            ) : null}
          </div>
        </div>
      ) : null}

      {picker}

      <CategoryFormDialog
        open={categoryDialogOpen}
        onOpenChange={setCategoryDialogOpen}
        editing={editingCategory}
        form={categoryForm}
        onFormChange={setCategoryForm}
        availableParentOptions={availableParentOptions}
        saving={categorySaving}
        canSubmit={canSubmitCategory}
        allowRoot={allowRoot && !categoryIds?.length}
        hasResource={hasResource}
        onSave={() => {
          setCategorySaving(true);
          handleSaveCategory()
            .catch((error) => {
              toast.error("保存失败", {
                description: resolveErrorMessage(error, "请稍后重试"),
              });
            })
            .finally(() => setCategorySaving(false));
        }}
      />

      {allowDelete ? <ConfirmDialog /> : null}
    </div>
  );
}