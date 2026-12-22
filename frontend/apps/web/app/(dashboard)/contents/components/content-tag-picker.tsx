"use client";

import * as React from "react";
import { FolderPlus, Plus } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  TreeSelectMultiple,
  type TreeNodeData,
} from "@workspace/ui/components/tree-select-multiple";
import {
  EMPTY_CATEGORY_FORM,
  EMPTY_TAG_FORM,
  parseAliases,
  type CategoryFormState,
  type TagFormState,
} from "@workspace/domains-tag/application";
import { Permission } from "@/components/permission";
import { createTag, createTagCategory } from "@/lib/tag-api";
import { fetchContentTagTree } from "@/lib/content-api";
import { CategoryFormDialog } from "../../tags/components/category-form-dialog";
import { TagFormDialog } from "../../tags/components/tag-form-dialog";
import { ROOT_VALUE } from "../../tags/components/tree-utils";
import {
  flattenContentCategoryOptions,
  flattenContentTagTree,
} from "./content-tag-tree";

const CATEGORY_PREFIX = "cat:";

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
  const [categoryForm, setCategoryForm] = React.useState<CategoryFormState>(
    EMPTY_CATEGORY_FORM,
  );

  const [tagDialogOpen, setTagDialogOpen] = React.useState(false);
  const [tagSaving, setTagSaving] = React.useState(false);
  const [tagForm, setTagForm] = React.useState<TagFormState>(EMPTY_TAG_FORM);

  const categoryOptions = React.useMemo(
    () => flattenContentCategoryOptions(tree),
    [tree],
  );

  const reloadTree = React.useCallback(async () => {
    const freshTree = await fetchContentTagTree();
    onTreeChange(flattenContentTagTree(freshTree));
  }, [onTreeChange]);

  const openCreateCategory = React.useCallback((parentId: string) => {
    setCategoryForm({
      ...EMPTY_CATEGORY_FORM,
      parentId,
    });
    setCategoryDialogOpen(true);
  }, []);

  const openCreateTag = React.useCallback((categoryId: string) => {
    setTagForm({
      ...EMPTY_TAG_FORM,
      categoryIds: [categoryId],
    });
    setTagDialogOpen(true);
  }, []);

  const handleSaveCategory = async () => {
    const payload = {
      name: categoryForm.name,
      parentId:
        categoryForm.parentId === ROOT_VALUE ? null : categoryForm.parentId,
      sort: Number(categoryForm.sort) || 0,
      description: categoryForm.description || null,
    };
    await createTagCategory(payload);
    toast.success("标签类别已创建");
    setCategoryDialogOpen(false);
    await reloadTree();
  };

  const handleSaveTag = async () => {
    const payload = {
      name: tagForm.name,
      slug: tagForm.slug || null,
      categoryIds: tagForm.categoryIds,
      color: tagForm.color || null,
      description: tagForm.description || null,
      aliases: parseAliases(tagForm.aliases),
    };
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
          if (!node.id.startsWith(CATEGORY_PREFIX)) return null;
          const categoryId = node.id.slice(CATEGORY_PREFIX.length);
          return (
            <>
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
        editing={null}
        form={categoryForm}
        onFormChange={setCategoryForm}
        availableParentOptions={categoryOptions}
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
        editing={null}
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
