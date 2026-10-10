"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { Badge } from "@workspace/ui/components/badge";
import { Button } from "@workspace/ui/components/button";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Pagination } from "@workspace/ui/components/pagination";
import { useConfirm } from "@workspace/ui/components/confirm";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { useHasResource } from "@/components/permission";
import {
  createTag,
  createTagCategory,
  deleteTag,
  deleteTagCategory,
  updateTag,
  updateTagCategory,
} from "@/lib/tag-api";
import type { Tag as TagModel, TagCategory, TagCategoryTreeNode } from "@workspace/domains-tag/domain";
import { CategoryTree } from "./category-tree";
import { TagsTable } from "./tags-table";
import { CategoryFormDialog } from "./category-form-dialog";
import { TagFormDialog } from "./tag-form-dialog";
import {
  ALL_CATEGORIES,
  ROOT_VALUE,
  flattenCategoryOptions,
} from "./tree-utils";

/** 「全部领域」哨兵：不做领域过滤。 */
const ALL_DOMAINS = "__all_domains__";
import {
  EMPTY_CATEGORY_FORM,
  type CategoryFormState,
} from "@workspace/domains-tag/application";
import { EMPTY_TAG_FORM, type TagFormState } from "@workspace/domains-tag/application";

interface TagsClientProps {
  domains: TagCategoryTreeNode[];
  tree: TagCategoryTreeNode[];
  initialRecords: TagModel[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
  initialCategoryId: string;
  initialDomain: string;
}

export function TagsClient({
  domains,
  tree,
  initialRecords,
  initialTotal,
  initialPage,
  initialSize,
  initialKeyword,
  initialCategoryId,
  initialDomain,
}: TagsClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();

  const page = initialPage;
  const size = initialSize;
  const keyword = initialKeyword;
  const selectedCategoryKey = initialCategoryId || ALL_CATEGORIES;
  const domainKey = initialDomain || ALL_DOMAINS;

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

  const { confirm, ConfirmDialog } = useConfirm();

  const canCreateTags = useHasResource("button.admin.tags.create");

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
        domain: domainKey === ALL_DOMAINS ? null : domainKey,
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
    [domainKey, keyword, page, pathname, router, selectedCategoryKey, size],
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

  const categoryName = React.useMemo(() => {
    const map = new Map<string, string>();
    const visit = (nodes: TagCategoryTreeNode[]) => {
      nodes.forEach((node) => {
        map.set(node.id, node.name);
        visit(node.children);
      });
    };
    visit(tree);
    return (id?: string | null) => (id ? map.get(id) ?? id : "-");
  }, [tree]);

  // 领域 = 「资源标签」(cat-res) 直接子分类（用户管理/权限管理/日程管理等），由服务端下发
  const domainOptions = React.useMemo(
    () => domains.map((node) => ({ id: node.id, name: node.name })),
    [domains],
  );

  const domainName = React.useMemo(
    () => domainOptions.find((option) => option.id === domainKey)?.name,
    [domainOptions, domainKey],
  );

  const selectedCategoryLabel = React.useMemo(() => {
    if (selectedCategoryKey !== ALL_CATEGORIES) return categoryName(selectedCategoryKey);
    if (domainName) return domainName;
    return "全部分类";
  }, [categoryName, domainName, selectedCategoryKey]);

  const availableParentOptions = React.useMemo(() => {
    const options = categoryOptions;
    return editingCategory
      ? options.filter((option) => option.value !== editingCategory.id)
      : options;
  }, [categoryOptions, editingCategory]);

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
      categoryId:
        selectedCategoryKey !== ALL_CATEGORIES
          ? selectedCategoryKey
          : (domainKey !== ALL_DOMAINS ? domainKey : undefined) ?? categoryOptions[0]?.value ?? "",
    });
    setTagDialogOpen(true);
  }, [categoryOptions, domainKey, selectedCategoryKey]);

  const openEditTag = React.useCallback((tag: TagModel) => {
    setEditingTag(tag);
    setTagForm({
      name: tag.name,
      categoryId: tag.categoryId,
      color: tag.color ?? "",
      description: tag.description ?? "",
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
    await deleteTagCategory(category.id);
    toast.success("标签分类已删除");
    if (selectedCategoryKey === category.id) {
      updateParams({ category: null, page: 1 });
    } else {
      refresh();
    }
  };

  const handleSaveTag = async () => {
    const payload = {
      name: tagForm.name,
      categoryId: tagForm.categoryId,
      color: tagForm.color || null,
      description: tagForm.description || null,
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
    await deleteTag(tag.id);
    toast.success("标签已删除");
    refresh();
  };

  const canSubmitCategory = Boolean(categoryForm.name.trim());
  const canSubmitTag = Boolean(tagForm.name.trim() && tagForm.categoryId);

  return (
    <div className="flex h-full flex-col gap-4 p-4">
      <div className="flex shrink-0 flex-wrap items-center gap-1" data-testid="tag-domain-tabs">
        <span className="mr-1 text-sm text-muted-foreground">领域</span>
        <Button
          size="sm"
          variant={domainKey === ALL_DOMAINS ? "default" : "ghost"}
          onClick={() => updateParams({ domain: null, category: null, page: 1 })}
        >
          全部
        </Button>
        {domainOptions.map((option) => (
          <Button
            key={option.id}
            size="sm"
            variant={domainKey === option.id ? "default" : "ghost"}
            onClick={() => updateParams({ domain: option.id, category: null, page: 1 })}
            data-testid="tag-domain-tab"
          >
            {option.name}
          </Button>
        ))}
      </div>

      <div className="flex min-h-0 flex-1 gap-4">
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
            categoryName={categoryName}
            onEdit={openEditTag}
            onDelete={(tag) => {
              handleDeleteTag(tag).catch(() => undefined);
            }}
          />
        </div>
      </section>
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
