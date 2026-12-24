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
  DEFAULT_TAG_COLOR,
  EMPTY_CATEGORY_FORM,
  EMPTY_TAG_FORM,
  parseAliases,
  resolveTagColor,
  type CategoryFormState,
  type CreateTagCategoryPayload,
  type CreateTagPayload,
  type TagFormState,
  type UpdateTagCategoryPayload,
  type UpdateTagPayload,
} from "@workspace/domains-tag/application";
import type {
  Tag as TagModel,
  TagCategory,
} from "@workspace/domains-tag/domain";
import {
  CATEGORY_PREFIX,
  TAG_PREFIX,
  collectTagCategorySubtreeIds,
  filterTagTreeByCategoryIds,
  flattenTagCategoryOptions,
} from "../lib/tag-tree";
import { CategoryFormDialog } from "./category-form-dialog";
import { TagFormDialog } from "./tag-form-dialog";

export interface TagPickerApi {
  fetchTag: (id: string) => Promise<TagModel>;
  createTag: (payload: CreateTagPayload) => Promise<TagModel>;
  updateTag: (id: string, payload: UpdateTagPayload) => Promise<TagModel>;
  deleteTag: (id: string) => Promise<void>;
  createTagCategory: (
    payload: CreateTagCategoryPayload,
  ) => Promise<TagCategory>;
  updateTagCategory: (
    id: string,
    payload: UpdateTagCategoryPayload,
  ) => Promise<TagCategory>;
  deleteTagCategory: (id: string) => Promise<void>;
}

export interface TagPickerProps {
  /** 外部传入的完整扁平标签树（类别 + 标签）。 */
  tree: TreeNodeData[];
  /** 树刷新后的回写回调。 */
  onTreeChange: (tree: TreeNodeData[]) => void;
  /** 增删改后重新加载标签树。 */
  reloadTree: () => Promise<TreeNodeData[]>;
  value: string[];
  onChange: (tagIds: string[]) => void;
  /** 最多可选择标签个数，0 表示不限制 */
  maxSelect?: number;
  /** 外部传入的限定根类别 ID 数组；仅展示/管理这些类别子树下的内容。 */
  categoryIds?: string[];
  /** 标签管理 API 集合。 */
  api: TagPickerApi;
  /** 资源码判定函数，默认全部放行。 */
  hasResource?: (resourceId?: string) => boolean;
  /** 是否允许删除类别与标签。 */
  allowDelete?: boolean;
  /** 是否渲染顶部标题与快捷新建按钮。 */
  showHeaderActions?: boolean;
  headerLabel?: string;
  categoryActionLabel?: string;
  tagActionLabel?: string;
  placeholder?: string;
  loading?: boolean;
  defaultExpandAll?: boolean;
}

function resolveErrorMessage(error: unknown, fallback: string): string {
  if (
    error &&
    typeof error === "object" &&
    "message" in error &&
    typeof (error as { message?: unknown }).message === "string" &&
    (error as { message: string }).message
  ) {
    return (error as { message?: string }).message ?? fallback;
  }
  return fallback;
}

/**
 * 前端对标签树进行模糊搜索过滤。
 * 匹配节点名称包含 query 的节点，并保留其所有祖先节点以维持树结构。
 */
function filterTreeBySearch(nodes: TreeNodeData[], query: string): TreeNodeData[] {
  const q = query.trim().toLowerCase();
  if (!q) return nodes;

  const matchedIds = new Set<string>();
  const idToNode = new Map(nodes.map((n) => [n.id, n]));
  const allIds = new Set(idToNode.keys());

  // 第一步：找出名称匹配的节点
  for (const node of nodes) {
    if (node.name.toLowerCase().includes(q)) {
      matchedIds.add(node.id);
    }
  }

  // 第二步：收集所有匹配节点的祖先，以维持树结构
  const collectAncestors = (id: string) => {
    const node = idToNode.get(id);
    if (node?.parentId && allIds.has(node.parentId) && !matchedIds.has(node.parentId)) {
      matchedIds.add(node.parentId);
      collectAncestors(node.parentId);
    }
  };

  matchedIds.forEach((id) => collectAncestors(id));

  return nodes.filter((n) => matchedIds.has(n.id));
}

export function TagPicker({
  tree,
  onTreeChange,
  reloadTree,
  value,
  onChange,
  categoryIds,
  api,
  maxSelect = 0,
  hasResource = () => true,
  allowDelete = false,
  showHeaderActions = false,
  headerLabel = "标签",
  categoryActionLabel = "标签类别",
  tagActionLabel = "标签",
  placeholder = "按分类选择标签…",
  loading = false,
  defaultExpandAll = true,
}: TagPickerProps) {
  const { confirm, ConfirmDialog } = useConfirm();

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

  const scopedTree = React.useMemo(
    () => filterTagTreeByCategoryIds(tree, categoryIds),
    [tree, categoryIds],
  );

  // 用 ref 存储最新的 scopedTree，让 onSearch 引用永远稳定，
  // 避免 TreeSelectMultiple 内部 useEffect([searchQuery, onSearch])
  // 因为 onSearch 引用变化而反复触发导致 Maximum update depth exceeded
  const scopedTreeRef = React.useRef(scopedTree);
  scopedTreeRef.current = scopedTree;

  const onSearch = React.useCallback(async (query: string): Promise<TreeNodeData[]> => {
    return filterTreeBySearch(scopedTreeRef.current, query);
  }, []);

  const categoryOptions = React.useMemo(
    () => flattenTagCategoryOptions(scopedTree),
    [scopedTree],
  );

  const availableParentOptions = React.useMemo(() => {
    if (!editingCategory) return categoryOptions;
    const excluded = collectTagCategorySubtreeIds(
      scopedTree,
      editingCategory.id,
    );
    return categoryOptions.filter((option) => !excluded.has(option.value));
  }, [categoryOptions, editingCategory, scopedTree]);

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

  const openCreateTag = React.useCallback((categoryId: string) => {
    setEditingTag(null);
    setTagForm({
      ...EMPTY_TAG_FORM,
      color: DEFAULT_TAG_COLOR,
      categoryIds: [categoryId],
    });
    setTagDialogOpen(true);
  }, []);

  const openEditTag = React.useCallback(
    async (tagId: string) => {
      try {
        const tag = await api.fetchTag(tagId);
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
          description: resolveErrorMessage(error, "请稍后重试"),
        });
      }
    },
    [api],
  );

  const handleSaveCategory = async () => {
    const payload = {
      name: categoryForm.name,
      parentId: categoryForm.parentId || null,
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
    const removedCategoryIds = collectTagCategorySubtreeIds(
      scopedTree,
      categoryId,
    );
    const removedCategoryKeys = new Set(
      [...removedCategoryIds].map((id) => `${CATEGORY_PREFIX}${id}`),
    );
    const remainingTagIds = new Set(
      scopedTree
        .filter(
          (node) =>
            node.id.startsWith(TAG_PREFIX) &&
            (!node.parentId || !removedCategoryKeys.has(node.parentId)),
        )
        .map((node) => node.id.slice(TAG_PREFIX.length)),
    );
    const removedTagIds = scopedTree
      .filter(
        (node) =>
          node.id.startsWith(TAG_PREFIX) &&
          node.parentId &&
          removedCategoryKeys.has(node.parentId),
      )
      .map((node) => node.id.slice(TAG_PREFIX.length))
      .filter((id) => !remainingTagIds.has(id));
    if (removedTagIds.length > 0) {
      onChange(value.filter((id) => !removedTagIds.includes(id)));
    }
    await reload();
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
      await api.updateTag(editingTag.id, payload);
      toast.success("标签已更新");
      setTagDialogOpen(false);
      await reload();
      return;
    }
    const created = await api.createTag(payload);
    toast.success("标签已创建");
    setTagDialogOpen(false);
    await reload();
    if (created?.id) {
      onChange([...new Set([...value, created.id])]);
    }
  };

  const handleDeleteTag = async (tagId: string) => {
    const ok = await confirm({
      title: "删除标签",
      description: "确定要删除该标签吗？此操作无法撤销。",
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await api.deleteTag(tagId);
    toast.success("标签已删除");
    onChange(value.filter((id) => id !== tagId));
    await reload();
  };

  const canSubmitCategory = Boolean(categoryForm.name.trim());
  const canSubmitTag = Boolean(
    tagForm.name.trim() && tagForm.categoryIds.length > 0,
  );

  const selectedTagKeys = value.map((id) => `${TAG_PREFIX}${id}`);

  const picker = (
    <TreeSelectMultiple
      data={scopedTree}
      value={selectedTagKeys}
      onSearch={onSearch}
      onValueChange={(next) => {
        const selected = next
          .filter((id) => id.startsWith(TAG_PREFIX))
          .map((id) => id.slice(TAG_PREFIX.length));
        if (maxSelect > 0 && selected.length > maxSelect) {
          // 超出限制，自动取消选择头部（最早选择）的标签，保留最后选中的 maxSelect 个
          const truncated = selected.slice(selected.length - maxSelect);
          toast.error(`最多只能选择 ${maxSelect} 个标签`);
          onChange(truncated);
        } else {
          onChange(selected);
        }
      }}
      placeholder={
        scopedTree.length
          ? placeholder
          : loading
            ? "加载中…"
            : "暂无可用标签"
      }
      disabled={!scopedTree.length}
      defaultExpandAll={defaultExpandAll}
      renderNodeActions={(node) => {
        if (node.id.startsWith(TAG_PREFIX)) {
          const tagId = node.id.slice(TAG_PREFIX.length);
          return (
            <>
              {hasResource("button.admin.tags.update") ? (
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
              ) : null}
              {allowDelete && hasResource("button.admin.tags.delete") ? (
                <button
                  type="button"
                  title="删除标签"
                  aria-label={`删除标签「${node.name}」`}
                  className="inline-flex size-5 items-center justify-center rounded text-muted-foreground opacity-70 transition-opacity hover:bg-accent hover:text-destructive hover:opacity-100"
                  onClick={(event) => {
                    event.stopPropagation();
                    void handleDeleteTag(tagId).catch((error) => {
                      toast.error("删除标签失败", {
                        description: resolveErrorMessage(error, "请稍后重试"),
                      });
                    });
                  }}
                >
                  <Trash2 className="size-3.5" />
                </button>
              ) : null}
            </>
          );
        }
        if (!node.id.startsWith(CATEGORY_PREFIX)) return null;
        const categoryId = node.id.slice(CATEGORY_PREFIX.length);
        return (
          <>
            {node.parentId && hasResource("button.admin.tag-categories.update") ? (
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
            ) : null}
            {hasResource("button.admin.tags.create") ? (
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
                  const rootCategory = scopedTree.find(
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
            {hasResource("button.admin.tags.create") ? (
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="h-7 px-2 text-xs"
                onClick={() => {
                  const rootCategory = scopedTree.find(
                    (node) =>
                      node.id.startsWith(CATEGORY_PREFIX) && !node.parentId,
                  );
                  if (!rootCategory) {
                    toast.error("暂无可用标签类别，请先在标签管理中创建");
                    return;
                  }
                  openCreateTag(rootCategory.id.slice(CATEGORY_PREFIX.length));
                }}
              >
                <Plus className="size-3.5" />
                {tagActionLabel}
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
        allowRoot={!categoryIds?.length}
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

      <TagFormDialog
        open={tagDialogOpen}
        onOpenChange={setTagDialogOpen}
        editing={editingTag}
        form={tagForm}
        onFormChange={setTagForm}
        categoryOptions={categoryOptions}
        saving={tagSaving}
        canSubmit={canSubmitTag}
        hasResource={hasResource}
        onSave={() => {
          setTagSaving(true);
          handleSaveTag()
            .catch((error) => {
              toast.error("保存失败", {
                description: resolveErrorMessage(error, "请稍后重试"),
              });
            })
            .finally(() => setTagSaving(false));
        }}
      />

      {allowDelete ? <ConfirmDialog /> : null}
    </div>
  );
}
