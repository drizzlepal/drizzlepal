"use client";

import * as React from "react";
import {
  FolderTree,
  Pencil,
  Plus,
  Tag as TagIcon,
  Trash2,
} from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Button } from "@workspace/ui/components/button";
import { useConfirm } from "@workspace/ui/components/confirm";
import { TreeSelectMultiple } from "@workspace/ui/components/tree-select-multiple";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import {
  EMPTY_CATEGORY_FORM,
  DEFAULT_TAG_COLOR,
  EMPTY_TAG_FORM,
  resolveTagColor,
  parseAliases,
  type CategoryFormState,
  type TagFormState,
} from "@workspace/domains-tag/application";
import {
  flattenCategoryIds,
  flattenCategoryOptions,
} from "@workspace/domains-tag/domain";
import type {
  Tag as TagModel,
  TagCategory,
  TagCategoryTreeNode,
} from "@workspace/domains-tag/domain";
import { SCHEDULE_TAG_CATEGORY_ID } from "@workspace/domains-schedule/domain";
import { Permission } from "@/components/permission";
import {
  createTag,
  createTagCategory,
  deleteTag,
  deleteTagCategory,
  fetchTagCategoryTree,
  fetchTags,
  updateTag,
  updateTagCategory,
} from "@/lib/tag-api";
import { CategoryFormDialog } from "../../tags/components/category-form-dialog";
import { TagFormDialog } from "../../tags/components/tag-form-dialog";
import { ROOT_VALUE } from "../../tags/components/tree-utils";

interface ScheduleTagPickerProps {
  open: boolean;
  value: string[];
  onChange: (value: string[]) => void;
  /** 页面初始标签树（后端已限定「日程相关」子树）；加载完成后由本地树接管。 */
  initialTree?: TreeNodeData[];
}

const TAG_PAGE_SIZE = 500;

export function ScheduleTagPicker({
  open,
  value,
  onChange,
  initialTree,
}: ScheduleTagPickerProps) {
  const { confirm, ConfirmDialog } = useConfirm();

  const [subtree, setSubtree] = React.useState<TagCategoryTreeNode | null>(
    null,
  );
  const [tags, setTags] = React.useState<TagModel[]>([]);
  const [loading, setLoading] = React.useState(false);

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

  const loadData = React.useCallback(async () => {
    setLoading(true);
    try {
      const tree = await fetchTagCategoryTree();
      const root =
        tree.find((node) => node.id === SCHEDULE_TAG_CATEGORY_ID) ?? null;
      if (!root) {
        setSubtree(null);
        setTags([]);
        return;
      }
      const categoryIds = flattenCategoryIds([root]);
      const pages = await Promise.all(
        categoryIds.map((categoryId) =>
          fetchTags({ categoryId, size: TAG_PAGE_SIZE }),
        ),
      );
      const tagMap = new Map<string, TagModel>();
      for (const page of pages) {
        for (const tag of page.records) {
          if (tag.categoryIds.some((id) => categoryIds.includes(id))) {
            tagMap.set(tag.id, tag);
          }
        }
      }
      setSubtree(root);
      setTags([...tagMap.values()]);
    } finally {
      setLoading(false);
    }
  }, []);

  React.useEffect(() => {
    if (!open) return;
    loadData().catch((error) => {
      toast.error("加载日程标签失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    });
  }, [open, loadData]);

  const categoryOptions = React.useMemo(
    () => (subtree ? flattenCategoryOptions([subtree]) : []),
    [subtree],
  );

  /**
   * 每个标签归属到子树内「最具体」的一个类别，避免同一标签在多个类别下重复渲染。
   * DFS 先序遍历，后访问（更深）的类别覆盖先访问（更浅）的类别。
   */
  const tagCategoryIdMap = React.useMemo(() => {
    const map = new Map<string, string>();
    if (!subtree) return map;
    const visit = (node: TagCategoryTreeNode) => {
      for (const tag of tags) {
        if (tag.categoryIds.includes(node.id)) {
          map.set(tag.id, node.id);
        }
      }
      node.children.forEach(visit);
    };
    visit(subtree);
    return map;
  }, [subtree, tags]);

  const selectData = React.useMemo<TreeNodeData[]>(() => {
    if (!subtree) return initialTree ?? [];
    const nodes: TreeNodeData[] = [];
    const visit = (node: TagCategoryTreeNode, parentId?: string) => {
      nodes.push({
        id: `cat:${node.id}`,
        name: node.name,
        parentId: parentId ? `cat:${parentId}` : undefined,
      });
      for (const tag of tags) {
        if (tagCategoryIdMap.get(tag.id) === node.id) {
          nodes.push({
            id: `tag:${tag.id}`,
            name: tag.name,
            parentId: `cat:${node.id}`,
            color: tag.color || DEFAULT_TAG_COLOR,
          });
        }
      }
      node.children.forEach((child) => visit(child, node.id));
    };
    visit(subtree);
    return nodes;
  }, [subtree, tags, tagCategoryIdMap, initialTree]);

  const openCreateCategory = React.useCallback((parentId?: string) => {
    setEditingCategory(null);
    setCategoryForm({
      ...EMPTY_CATEGORY_FORM,
      parentId: parentId ?? SCHEDULE_TAG_CATEGORY_ID,
    });
    setCategoryDialogOpen(true);
  }, []);

  const openEditCategory = React.useCallback((category: TagCategory) => {
    setEditingCategory(category);
    setCategoryForm({
      name: category.name,
      parentId: category.parentId ?? SCHEDULE_TAG_CATEGORY_ID,
      sort: String(category.sort ?? 0),
      description: category.description ?? "",
    });
    setCategoryDialogOpen(true);
  }, []);

  const openCreateTag = React.useCallback(
    (categoryId?: string) => {
      setEditingTag(null);
      setTagForm({
        ...EMPTY_TAG_FORM,
        color: DEFAULT_TAG_COLOR,
        categoryIds: [categoryId ?? SCHEDULE_TAG_CATEGORY_ID],
      });
      setTagDialogOpen(true);
    },
    [],
  );

  const openEditTag = React.useCallback((tag: TagModel) => {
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
  }, []);

  const reload = React.useCallback(() => {
    loadData().catch((error) => {
      toast.error("刷新日程标签失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    });
  }, [loadData]);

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
      toast.success("子类别已更新");
    } else {
      await createTagCategory(payload);
      toast.success("子类别已创建");
    }
    setCategoryDialogOpen(false);
    reload();
  };

  const handleDeleteCategory = async (category: TagCategory) => {
    const ok = await confirm({
      title: "删除子类别",
      description: `确定要删除子类别「${category.name}」吗？其下子类别与标签将一并移除，此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteTagCategory(category.id);
    toast.success("子类别已删除");
    const removedIds = flattenCategoryIds([category as TagCategoryTreeNode]);
    const removedTagIds = tags
      .filter((tag) =>
        tag.categoryIds.some((categoryId) => removedIds.includes(categoryId)),
      )
      .map((tag) => tag.id);
    if (removedTagIds.length > 0) {
      onChange(value.filter((id) => !removedTagIds.includes(id)));
    }
    reload();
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
    } else {
      await createTag(payload);
      toast.success("标签已创建");
    }
    setTagDialogOpen(false);
    reload();
  };

  const handleDeleteTag = async (tag: TagModel) => {
    const ok = await confirm({
      title: "删除标签",
      description: `确定要删除标签「${tag.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteTag(tag.id);
    toast.success("标签已删除");
    onChange(value.filter((id) => id !== tag.id));
    reload();
  };

  const availableParentOptions = React.useMemo(
    () =>
      editingCategory
        ? categoryOptions.filter(
            (option) => option.value !== editingCategory.id,
          )
        : categoryOptions,
    [categoryOptions, editingCategory],
  );

  const canSubmitCategory = Boolean(categoryForm.name.trim());
  const canSubmitTag = Boolean(
    tagForm.name.trim() && tagForm.categoryIds.length > 0,
  );

  const selectedTagKeys = value.map((id) => `tag:${id}`);

  const renderCategoryNode = (node: TagCategoryTreeNode, depth: number) => {
    const isRoot = node.id === SCHEDULE_TAG_CATEGORY_ID;
    const nodeTags = tags.filter(
      (tag) => tagCategoryIdMap.get(tag.id) === node.id,
    );
    return (
      <div key={node.id}>
        <div
          className="group flex items-center gap-2 rounded-md px-2 py-1 text-sm hover:bg-accent/50"
          style={{ paddingLeft: `${depth * 16 + 8}px` }}
        >
          <FolderTree className="size-3.5 shrink-0 text-primary" />
          <span className="flex-1 truncate">{node.name}</span>
          {!isRoot ? (
            <div className="flex shrink-0 items-center gap-0.5 opacity-0 transition-opacity group-hover:opacity-100">
              <Permission resource="button.admin.tag-categories.update">
                <button
                  type="button"
                  className="inline-flex size-6 items-center justify-center rounded-md text-muted-foreground hover:bg-accent hover:text-foreground"
                  onClick={() => openEditCategory(node)}
                >
                  <Pencil className="size-3.5" />
                </button>
              </Permission>
              <Permission resource="button.admin.tag-categories.delete">
                <button
                  type="button"
                  className="inline-flex size-6 items-center justify-center rounded-md text-muted-foreground hover:bg-accent hover:text-destructive"
                  onClick={() => {
                    handleDeleteCategory(node).catch((error) => {
                      toast.error("删除子类别失败", {
                        description: getErrorMessage(error, "请稍后重试"),
                      });
                    });
                  }}
                >
                  <Trash2 className="size-3.5" />
                </button>
              </Permission>
            </div>
          ) : null}
        </div>
        {nodeTags.map((tag) => (
          <div
            key={tag.id}
            className="group flex items-center gap-2 rounded-md px-2 py-1 text-sm hover:bg-accent/50"
            style={{ paddingLeft: `${(depth + 1) * 16 + 8}px` }}
          >
            {tag.color ? (
              <span
                className="size-2.5 shrink-0 rounded-full"
                style={{ backgroundColor: tag.color }}
              />
            ) : (
              <TagIcon className="size-3.5 shrink-0 text-muted-foreground" />
            )}
            <span className="flex-1 truncate">{tag.name}</span>
            <div className="flex shrink-0 items-center gap-0.5 opacity-0 transition-opacity group-hover:opacity-100">
              <Permission resource="button.admin.tags.update">
                <button
                  type="button"
                  className="inline-flex size-6 items-center justify-center rounded-md text-muted-foreground hover:bg-accent hover:text-foreground"
                  onClick={() => openEditTag(tag)}
                >
                  <Pencil className="size-3.5" />
                </button>
              </Permission>
              <Permission resource="button.admin.tags.delete">
                <button
                  type="button"
                  className="inline-flex size-6 items-center justify-center rounded-md text-muted-foreground hover:bg-accent hover:text-destructive"
                  onClick={() => {
                    handleDeleteTag(tag).catch((error) => {
                      toast.error("删除标签失败", {
                        description: getErrorMessage(error, "请稍后重试"),
                      });
                    });
                  }}
                >
                  <Trash2 className="size-3.5" />
                </button>
              </Permission>
            </div>
          </div>
        ))}
        {node.children.map((child) => renderCategoryNode(child, depth + 1))}
      </div>
    );
  };

  return (
    <div className="space-y-2">
      <div className="flex items-center justify-between">
        <label className="text-sm font-medium">标签</label>
        <div className="flex items-center gap-1">
          <Permission resource="button.admin.tag-categories.create">
            <Button
              type="button"
              variant="outline"
              size="sm"
              className="h-7 px-2 text-xs"
              onClick={() => openCreateCategory()}
            >
              <Plus className="size-3.5" />
              子类别
            </Button>
          </Permission>
          <Permission resource="button.admin.tags.create">
            <Button
              type="button"
              variant="outline"
              size="sm"
              className="h-7 px-2 text-xs"
              onClick={() => openCreateTag()}
            >
              <Plus className="size-3.5" />
              标签
            </Button>
          </Permission>
        </div>
      </div>
      <TreeSelectMultiple
        data={selectData}
        value={selectedTagKeys}
        onValueChange={(next) =>
          onChange(
            next
              .filter((id) => id.startsWith("tag:"))
              .map((id) => id.slice("tag:".length)),
          )
        }
        placeholder={
          selectData.length
            ? "按分类选择标签…"
            : loading
              ? "加载中…"
              : "暂无可用标签"
        }
        disabled={loading && !selectData.length}
      />
      <div className="max-h-56 overflow-auto rounded-xl border border-border/60 bg-background/60 p-1.5">
        {subtree ? (
          renderCategoryNode(subtree, 0)
        ) : (
          <p className="px-2 py-3 text-center text-xs text-muted-foreground">
            {loading
              ? "加载日程标签结构…"
              : "「日程相关」类别不存在，请先在标签管理中创建。"}
          </p>
        )}
      </div>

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

      <ConfirmDialog />
    </div>
  );
}
