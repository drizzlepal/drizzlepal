"use client";

import * as React from "react";
import { FolderPlus, Pencil, Plus } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  TreeSelectMultiple,
  type TreeNodeData,
} from "@workspace/ui/components/tree-select-multiple";
import {
  EMPTY_CATEGORY_FORM,
  DEFAULT_TAG_COLOR,
  EMPTY_TAG_FORM,
  resolveTagColor,
  parseAliases,
  type CategoryFormState,
  type TagFormState,
} from "@workspace/domains-tag/application";
import type {
  Tag as TagModel,
  TagCategory,
} from "@workspace/domains-tag/domain";
import { Permission } from "@/components/permission";
import {
  createTag,
  createTagCategory,
  fetchTag,
  updateTag,
  updateTagCategory,
} from "@/lib/tag-api";
import { fetchContentTagTree } from "@/lib/content-api";
import { CategoryFormDialog } from "../../tags/components/category-form-dialog";
import { TagFormDialog } from "../../tags/components/tag-form-dialog";
import { ROOT_VALUE } from "../../tags/components/tree-utils";
import {
  collectContentCategorySubtreeIds,
  flattenContentCategoryOptions,
  flattenContentTagTree,
} from "./content-tag-tree";

const CATEGORY_PREFIX = "cat:";
const TAG_PREFIX = "tag:";

interface ContentTagPickerProps {
  tree: TreeNodeData[];
  onTreeChange: (tree: TreeNodeData[]) => void;
  value: string[];
  onChange: (tagIds: string[]) => void;
}

export function ContentTagPicker({
  tree,
  onTreeChange,
  value,
  onChange,
}: ContentTagPickerProps) {
  const [categoryDialogOpen, setCategoryDialogOpen] = React.useState(false);
  const [categorySaving, setCategorySaving] = React.useState(false);
  const [editingCategory, setEditingCategory] =
    React.useState<TagCategory | null>(null);
  const [categoryForm, setCategoryForm] = React.useState<CategoryFormState>(
    EMPTY_CATEGORY_FORM,
  );

  const [tagDialogOpen, setTagDialogOpen] = React.useState(false);
  const [tagSaving, setTagSaving] = React.useState(false);
  const [editingTag, setEditingTag] = React.useState<TagModel | null>(null);
  const [tagForm, setTagForm] = React.useState<TagFormState>(EMPTY_TAG_FORM);

  const categoryOptions = React.useMemo(
    () => flattenContentCategoryOptions(tree),
    [tree],
  );

  const availableParentOptions = React.useMemo(() => {
    if (!editingCategory) return categoryOptions;
    const excluded = collectContentCategorySubtreeIds(
      tree,
      editingCategory.id,
    );
    return categoryOptions.filter((option) => !excluded.has(option.value));
  }, [categoryOptions, editingCategory, tree]);

  const reloadTree = React.useCallback(async () => {
    const freshTree = await fetchContentTagTree();
    onTreeChange(flattenContentTagTree(freshTree));
  }, [onTreeChange]);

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
      parentId: parentId ?? ROOT_VALUE,
      sort: String(sort),
      description,
    });
    setCategoryDialogOpen(true);
  }, []);

  const openCreateTag = React.useCallback((categoryId: string) => {
    setEditingTag(null);
    setTagForm({
      ...EMPTY_TAG_FORM,
      color: DEFAULT_TAG_COLOR,
      categoryIds: [categoryId],
    });
    setTagDialogOpen(true);
  }, []);

  const openEditTag = React.useCallback(async (tagId: string) => {
    try {
      const tag = await fetchTag(tagId);
      setEditingTag(tag);
      setTagForm({
        name: tag.name,
        slug: tag.slug ?? "",
        categoryIds: [...tag.categoryIds],
        color: tag.color || DEFAULT_TAG_COLOR,
        description: tag.description ?? "",
        aliases: (tag.aliases ?? []).join("\n"),
      });
      setTagDialogOpen(true);
    } catch (error) {
      toast.error("加载标签失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    }
  }, []);

  const handleSaveCategory = async () => {
    const payload = {
      name: categoryForm.name,
      parentId:
        categoryForm.parentId === ROOT_VALUE ? null : categoryForm.parentId,
      sort: Number(categoryForm.sort) || 0,
      description: categoryForm.description || null,
    };
    if (editingCategory) {
      await updateTagCategory(editingCategory.id, payload);
      toast.success("标签类别已更新");
    } else {
      await createTagCategory(payload);
      toast.success("标签类别已创建");
    }
    setCategoryDialogOpen(false);
    await reloadTree();
  };

  const handleSaveTag = async () => {
    const payload = {
      name: tagForm.name,
      slug: tagForm.slug || null,
      categoryIds: tagForm.categoryIds,
      color: resolveTagColor(tagForm.color),
      description: tagForm.description || null,
      aliases: parseAliases(tagForm.aliases),
    };
    if (editingTag) {
      await updateTag(editingTag.id, payload);
      toast.success("标签已更新");
      setTagDialogOpen(false);
      await reloadTree();
      return;
    }
    const created = await createTag(payload);
    toast.success("标签已创建");
    setTagDialogOpen(false);
    await reloadTree();
    if (created?.id) {
      onChange([...new Set([...value, created.id])]);
    }
  };

  const canSubmitCategory = Boolean(categoryForm.name.trim());
  const canSubmitTag = Boolean(
    tagForm.name.trim() && tagForm.categoryIds.length > 0,
  );

  const selectedTagKeys = value.map((id) => `tag:${id}`);

  return (
    <>
      <TreeSelectMultiple
        data={tree}
        value={selectedTagKeys}
        onValueChange={(next) =>
          onChange(
            next
              .filter((id) => id.startsWith("tag:"))
              .map((id) => id.slice("tag:".length)),
          )
        }
        placeholder={tree.length ? "按分类选择标签…" : "暂无可用标签"}
        disabled={!tree.length}
        defaultExpandAll
        renderNodeActions={(node) => {
          if (node.id.startsWith(TAG_PREFIX)) {
            const tagId = node.id.slice(TAG_PREFIX.length);
            return (
              <Permission resource="button.admin.tags.update">
                <button
                  type="button"
                  title="修改父类别"
                  aria-label={`修改标签「${node.name}」的父类别`}
                  className="inline-flex size-5 items-center justify-center rounded text-muted-foreground opacity-70 transition-opacity hover:bg-accent hover:text-foreground hover:opacity-100"
                  onClick={(event) => {
                    event.stopPropagation();
                    void openEditTag(tagId);
                  }}
                >
                  <Pencil className="size-3.5" />
                </button>
              </Permission>
            );
          }
          if (!node.id.startsWith(CATEGORY_PREFIX)) return null;
          const categoryId = node.id.slice(CATEGORY_PREFIX.length);
          return (
            <>
              {node.parentId ? (
                <Permission resource="button.admin.tag-categories.update">
                  <button
                    type="button"
                    title="修改父类别"
                    aria-label={`修改标签类别「${node.name}」的父类别`}
                    className="inline-flex size-5 items-center justify-center rounded text-muted-foreground opacity-70 transition-opacity hover:bg-accent hover:text-foreground hover:opacity-100"
                    onClick={(event) => {
                      event.stopPropagation();
                      openEditCategory(node);
                    }}
                  >
                    <Pencil className="size-3.5" />
                  </button>
                </Permission>
              ) : null}
              <Permission resource="button.admin.tag-categories.create">
                <button
                  type="button"
                  title="新建标签类别"
                  aria-label={`在「${node.name}」下新建标签类别`}
                  className="inline-flex size-5 items-center justify-center rounded text-muted-foreground opacity-70 transition-opacity hover:bg-accent hover:text-foreground hover:opacity-100"
                  onClick={(event) => {
                    event.stopPropagation();
                    openCreateCategory(categoryId);
                  }}
                >
                  <FolderPlus className="size-3.5" />
                </button>
              </Permission>
              <Permission resource="button.admin.tags.create">
                <button
                  type="button"
                  title="新建标签"
                  aria-label={`在「${node.name}」下新建标签`}
                  className="inline-flex size-5 items-center justify-center rounded text-muted-foreground opacity-70 transition-opacity hover:bg-accent hover:text-foreground hover:opacity-100"
                  onClick={(event) => {
                    event.stopPropagation();
                    openCreateTag(categoryId);
                  }}
                >
                  <Plus className="size-3.5" />
                </button>
              </Permission>
            </>
          );
        }}
      />

      <CategoryFormDialog
        open={categoryDialogOpen}
        onOpenChange={setCategoryDialogOpen}
        editing={editingCategory}
        form={categoryForm}
        onFormChange={setCategoryForm}
        availableParentOptions={availableParentOptions}
        saving={categorySaving}
        canSubmit={canSubmitCategory}
        allowRoot={false}
        onSave={() => {
          setCategorySaving(true);
          handleSaveCategory()
            .catch((error) => {
              toast.error("保存失败", {
                description: getErrorMessage(error, "请稍后重试"),
              });
            })
            .finally(() => setCategorySaving(false));
        }}
      />

      <TagFormDialog
        open={tagDialogOpen}
        onOpenChange={setTagDialogOpen}
        editing={editingTag}
        form={tagForm}
        onFormChange={setTagForm}
        categoryOptions={categoryOptions}
        saving={tagSaving}
        canSubmit={canSubmitTag}
        onSave={() => {
          setTagSaving(true);
          handleSaveTag()
            .catch((error) => {
              toast.error("保存失败", {
                description: getErrorMessage(error, "请稍后重试"),
              });
            })
            .finally(() => setTagSaving(false));
        }}
      />
    </>
  );
}
