"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { Badge } from "@workspace/ui/components/badge";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Pagination } from "@workspace/ui/components/pagination";
import { useConfirm } from "@workspace/ui/components/confirm";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { useResourceChecker } from "@/components/permission";
import {
  createTag,
  createTagCategory,
  deleteTag,
  deleteTagCategory,
  fetchTag,
  fetchTagCategoryTree,
  mergeTags,
  updateTag,
  updateTagCategory,
} from "@/lib/client/apis/tag-api";
import { tagPickerApi } from "@/lib/client/apis/tag-picker-api";
import type { Tag as TagModel, TagCategory, TagCategoryTreeNode } from "@workspace/domains-tag/domain";
import { CategoryTree } from "./category-tree";
import { TagsTable } from "./tags-table";
import { CategoryFormDialog, TagFormDialog } from "@workspace/business-ui/components";
import { TagMergeDialog } from "./tag-merge-dialog";
import {
  ALL_CATEGORIES,
  ROOT_VALUE,
  flattenCategoryOptions,
} from "./tree-utils";
import {
  EMPTY_CATEGORY_FORM,
  type CategoryFormState,
} from "@workspace/domains-tag/application";
import {
  DEFAULT_TAG_COLOR,
  EMPTY_TAG_FORM,
  resolveTagColor,
  type TagFormState,
  parseAliases,
} from "@workspace/domains-tag/application";
import {
  CATEGORY_PREFIX,
  TAG_PREFIX,
  flattenTagCategoryTree,
} from "@workspace/business-ui/lib/tag-tree";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import type { TagPickerApi } from "@workspace/business-ui/components/tag-picker";
import { TagCategoryPickerApi } from "@workspace/business-ui/components/tag-category-picker";

interface TagsClientProps {
  tree: TagCategoryTreeNode[];
  initialRecords: TagModel[];
  allTags: TagModel[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
  initialCategoryId: string;
}

export function TagsClient({
  tree,
  initialRecords,
  allTags,
  initialTotal,
  initialPage,
  initialSize,
  initialKeyword,
  initialCategoryId,
}: TagsClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();

  const page = initialPage;
  const size = initialSize;
  const keyword = initialKeyword;
  const selectedCategoryKey = initialCategoryId || ALL_CATEGORIES;

  const [keywordInput, setKeywordInput] = React.useState(initialKeyword);
  const [tagDialogOpen, setTagDialogOpen] = React.useState(false);
  const [tagSaving, setTagSaving] = React.useState(false);
  const [editingTag, setEditingTag] = React.useState<TagModel | null>(null);
  const [tagForm, setTagForm] = React.useState<TagFormState>(EMPTY_TAG_FORM);

  const [categoryDialogOpen, setCategoryDialogOpen] = React.useState(false);
  const [categorySaving, setCategorySaving] = React.useState(false);
  const [editingCategory, setEditingCategory] = React.useState<TagCategory | null>(null);
  const [categoryForm, setCategoryForm] = React.useState<CategoryFormState>(
    EMPTY_CATEGORY_FORM,
  );

  const [mergeDialogOpen, setMergeDialogOpen] = React.useState(false);
  const [mergeSaving, setMergeSaving] = React.useState(false);
  const [mergeSource, setMergeSource] = React.useState<TagModel | null>(null);
  const [mergeTargetId, setMergeTargetId] = React.useState("");

  const { confirm, ConfirmDialog } = useConfirm();

  // 新建标签需 api.admin.tags.create 资源码，未授权时不渲染工具条上的新建按钮
  const hasResource = useResourceChecker();
  const canCreateTags = hasResource("api.admin.tags.create");

  React.useEffect(() => {
    setKeywordInput(keyword);
  }, [keyword]);

  const updateParams = React.useCallback(
    (patch: Record<string, string | number | null>) => {
      const params = new URLSearchParams();
      const entries: Record<string, string | number | null> = {
        page: page === 1 ? null : page,
        size: size === 20 ? null : size,
        keyword: keyword || null,
        category:
          selectedCategoryKey === ALL_CATEGORIES
            ? null
            : selectedCategoryKey,
        ...patch,
      };
      Object.entries(entries).forEach(([key, value]) => {
        if (value === null || value === "" || value === undefined) return;
        if (key === "page" && Number(value) === 1) return;
        if (key === "size" && Number(value) === 20) return;
        params.set(key, String(value));
      });
      const query = params.toString();
      startTransition(() => {
        router.replace(query ? `${pathname}?${query}` : pathname, {
          scroll: false,
        });
      });
    },
    [keyword, page, pathname, router, selectedCategoryKey, size],
  );

  React.useEffect(() => {
    const timer = window.setTimeout(() => {
      if (keywordInput !== keyword) {
        updateParams({ keyword: keywordInput || null, page: 1 });
      }
    }, 400);
    return () => window.clearTimeout(timer);
  }, [keyword, keywordInput, updateParams]);

  const refresh = React.useCallback(() => {
    startTransition(() => router.refresh());
  }, [router]);

  const categoryOptions = React.useMemo(
    () => flattenCategoryOptions(tree),
    [tree],
  );

  const categoryNameMap = React.useMemo(() => {
    const map = new Map<string, string>();
    const visit = (nodes: TagCategoryTreeNode[]) => {
      nodes.forEach((node) => {
        map.set(node.id, node.name);
        visit(node.children);
      });
    };
    visit(tree);
    return map;
  }, [tree]);

  const categoryNames = React.useCallback(
    (ids: string[]) => ids.map((id) => categoryNameMap.get(id) ?? id),
    [categoryNameMap],
  );

  const selectedCategoryLabel = React.useMemo(() => {
    if (selectedCategoryKey === ALL_CATEGORIES) return "全部分类";
    return categoryNameMap.get(selectedCategoryKey) ?? selectedCategoryKey;
  }, [categoryNameMap, selectedCategoryKey]);

  const availableParentOptions = React.useMemo(() => {
    const options = categoryOptions;
    return editingCategory
      ? options.filter((option) => option.value !== editingCategory.id)
      : options;
  }, [categoryOptions, editingCategory]);

  // 转换为 TreeNodeData[] 供 TagCategoryPicker 使用（仅类别，无标签）
  const tagTree = React.useMemo(
    () => flattenTagCategoryTree(tree),
    [tree],
  );

  // 转换为包含标签节点的 TreeNodeData[] 供 TagPicker 使用（合并标签目标选择）
  const buildTagTree = React.useCallback(
    (rawTree: TagCategoryTreeNode[]): TreeNodeData[] => {
      const categoryNodes = flattenTagCategoryTree(rawTree);
      const tagNodes: TreeNodeData[] = allTags.map((tag) => {
        const categoryId = tag.categoryIds?.[0] || "";
        return {
          id: `${TAG_PREFIX}${tag.id}`,
          name: tag.name,
          parentId: categoryId ? `${CATEGORY_PREFIX}${categoryId}` : undefined,
          color: tag.color ?? "",
          data: { kind: "tag" },
        };
      });
      return [...categoryNodes, ...tagNodes];
    },
    [allTags],
  );

  const tagTreeWithTags = React.useMemo(
    () => buildTagTree(tree),
    [tree, buildTagTree],
  );

  // 重新加载标签树（用于分类选择器刷新）
  const reloadTagTree = React.useCallback(async () => {
    const freshTree = await fetchTagCategoryTree();
    return flattenTagCategoryTree(freshTree);
  }, []);

  // 重新加载标签树（用于 TagPicker 刷新，包含标签节点）
  const reloadMergeTree = React.useCallback(async () => {
    const freshTree = await fetchTagCategoryTree();
    return buildTagTree(freshTree);
  }, [buildTagTree]);

  // 标签类别管理 API（供 TagCategoryPicker 使用）
  const categoryApi: TagCategoryPickerApi = React.useMemo(
    () => ({
      createTagCategory,
      updateTagCategory,
      deleteTagCategory,
    }),
    [],
  );

  // 标签选择器 API（供 TagPicker 使用）
  const mergeApi: TagPickerApi = React.useMemo(() => tagPickerApi, []);

  const openCreateCategory = React.useCallback(
    (parentId?: string) => {
      setEditingCategory(null);
      setCategoryForm({
        ...EMPTY_CATEGORY_FORM,
        parentId:
          parentId && parentId !== ALL_CATEGORIES ? parentId : ROOT_VALUE,
      });
      setCategoryDialogOpen(true);
    },
    [],
  );

  const openEditCategory = React.useCallback((category: TagCategory) => {
    setEditingCategory(category);
    setCategoryForm({
      name: category.name,
      parentId: category.parentId ?? ROOT_VALUE,
      sort: String(category.sort ?? 0),
      description: category.description ?? "",
    });
    setCategoryDialogOpen(true);
  }, []);

  const openCreateTag = React.useCallback(() => {
    setEditingTag(null);
    setTagForm({
      ...EMPTY_TAG_FORM,
      color: DEFAULT_TAG_COLOR,
      categoryIds:
        selectedCategoryKey !== ALL_CATEGORIES
          ? [selectedCategoryKey]
          : categoryOptions[0]
            ? [categoryOptions[0].value]
            : [],
    });
    setTagDialogOpen(true);
  }, [categoryOptions, selectedCategoryKey]);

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
      toast.success("标签分类已更新");
    } else {
      await createTagCategory(payload);
      toast.success("标签分类已创建");
    }

    setCategoryDialogOpen(false);
    refresh();
  };

  const handleDeleteCategory = async (category: TagCategory) => {
    const ok = await confirm({
      title: "删除标签分类",
      description: `确定要删除标签分类「${category.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    try {
      await deleteTagCategory(category.id);
      toast.success("标签分类已删除");
      if (selectedCategoryKey === category.id) {
        updateParams({ category: null, page: 1 });
      } else {
        refresh();
      }
    } catch (error) {
      toast.error("删除失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    }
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
    refresh();
  };

  const handleDeleteTag = async (tag: TagModel) => {
    const ok = await confirm({
      title: "删除标签",
      description: `确定要删除标签「${tag.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    try {
      await deleteTag(tag.id);
      toast.success("标签已删除");
      refresh();
    } catch (error) {
      toast.error("删除失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    }
  };

  const openMergeTag = React.useCallback((tag: TagModel) => {
    setMergeSource(tag);
    setMergeTargetId("");
    setMergeDialogOpen(true);
  }, []);

  const handleMergeTag = async () => {
    if (!mergeSource || !mergeTargetId) return;
    await mergeTags({ sourceId: mergeSource.id, targetId: mergeTargetId });
    toast.success("标签已合并");
    setMergeDialogOpen(false);
    refresh();
  };

  const canSubmitCategory = Boolean(categoryForm.name.trim());
  const canSubmitTag = Boolean(
    tagForm.name.trim() && tagForm.categoryIds.length > 0,
  );

  return (
    <div className="flex h-full gap-4 p-4">
      <CategoryTree
        tree={tree}
        selectedKey={selectedCategoryKey}
        onSelect={(key) =>
          updateParams({
            category: key === ALL_CATEGORIES ? null : key,
            page: 1,
          })
        }
        onCreate={openCreateCategory}
        onEdit={openEditCategory}
        onDelete={(category) => {
          handleDeleteCategory(category).catch(() => undefined);
        }}
      />

      <section className="flex min-w-0 flex-1 flex-col gap-4">
        <AdminToolbar
          title="标签管理"
          description={`当前分类：${selectedCategoryLabel}`}
          keyword={keywordInput}
          onKeywordChange={(value) => {
            setKeywordInput(value);
          }}
          onCreate={openCreateTag}
          createLabel="新建标签"
          createAccess={canCreateTags}
          extra={
            selectedCategoryKey !== ALL_CATEGORIES ? (
              <Badge variant="secondary" className="h-10 rounded-full px-4 text-sm">
                {selectedCategoryLabel}
              </Badge>
            ) : null
          }
        />

        <Pagination
          className="shrink-0"
          total={initialTotal}
          page={page}
          pageSize={size}
          onPageChange={(nextPage) => updateParams({ page: nextPage })}
          onPageSizeChange={(nextSize) => updateParams({ size: nextSize, page: 1 })}
        />

        <div className="min-h-0 flex-1">
          <TagsTable
            records={initialRecords}
            loading={isPending}
            categoryNames={categoryNames}
            onEdit={openEditTag}
            onDelete={(tag) => {
              handleDeleteTag(tag).catch(() => undefined);
            }}
            onMerge={openMergeTag}
          />
        </div>
      </section>

      <CategoryFormDialog
        open={categoryDialogOpen}
        onOpenChange={setCategoryDialogOpen}
        editing={editingCategory}
        form={categoryForm}
        onFormChange={setCategoryForm}
        availableParentOptions={availableParentOptions}
        saving={categorySaving}
        canSubmit={canSubmitCategory}
        hasResource={hasResource}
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
        hasResource={hasResource}
        tagTree={tagTree}
        reloadTagTree={reloadTagTree}
        categoryApi={categoryApi}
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

      <TagMergeDialog
        open={mergeDialogOpen}
        onOpenChange={setMergeDialogOpen}
        source={mergeSource}
        tree={tagTreeWithTags}
        api={mergeApi}
        reloadTree={reloadMergeTree}
        onTreeChange={() => {
          // TagPicker 树变化时不需要额外处理，合并只关心目标标签 ID
        }}
        targetId={mergeTargetId}
        onTargetIdChange={setMergeTargetId}
        saving={mergeSaving}
        canSubmit={Boolean(mergeSource && mergeTargetId)}
        onSave={() => {
          setMergeSaving(true);
          handleMergeTag()
            .catch((error) => {
              toast.error("合并失败", {
                description: getErrorMessage(error, "请稍后重试"),
              });
            })
            .finally(() => setMergeSaving(false));
        }}
      />

      <ConfirmDialog />
    </div>
  );
}
