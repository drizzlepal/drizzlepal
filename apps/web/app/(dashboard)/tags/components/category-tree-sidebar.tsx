"use client";

import { useState, useEffect, useCallback } from "react";
import { Confirm } from "@workspace/ui/components/confirm";
import {
  fetchTagCategories,
  createTagCategory,
  updateTagCategory,
  deleteTagCategory,
} from "@/lib/tag-api";
import { CategoryForm } from "./category-form";
import {
  TreeSidebar,
  type FlatNode,
  type TreeNode,
  type TreeAction,
} from "@workspace/ui/components/tree-sidebar";
import { Plus, Pencil, Trash2 } from "lucide-react";
import { getColorValue, RGBA_COLOR_OPTIONS } from "@workspace/ui/lib/color-utils";

interface CategoryTreeSidebarProps {
  selectedCategoryId: string | null;
  onCategorySelect: (categoryId: string | null) => void;
  onCategoriesChange: () => void;
}

interface FlatCategory {
  id: string;
  name: string;
  slug: string;
  description: string;
  color: string;
  parentId?: string;
}

export function CategoryTreeSidebar({
  selectedCategoryId,
  onCategorySelect,
  onCategoriesChange,
}: CategoryTreeSidebarProps) {
  const [categories, setCategories] = useState<FlatCategory[]>([]);
  const [loading, setLoading] = useState(true);

  const [formOpen, setFormOpen] = useState(false);
  const [editingCategory, setEditingCategory] = useState<{
    name: string;
    slug: string;
    description: string;
    color: string;
  } | null>(null);
  const [parentCategoryId, setParentCategoryId] = useState<string | undefined>(
    undefined,
  );
  const [submitting, setSubmitting] = useState(false);
  const [formData, setFormData] = useState({
    name: "",
    slug: "",
    description: "",
    color: RGBA_COLOR_OPTIONS[3]!.value as string,
  });

  const [deleteConfirmOpen, setDeleteConfirmOpen] = useState(false);
  const [deletingCategory, setDeletingCategory] = useState<FlatCategory | null>(
    null,
  );
  const [deleteConfirming, setDeleteConfirming] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const loadCategories = useCallback(async () => {
    setLoading(true);
    try {
      const response = await fetchTagCategories({});
      setCategories(response.data as FlatCategory[]);
    } catch (error) {
      console.error("Failed to fetch categories:", error);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadCategories();
  }, [loadCategories]);

  const hasChildren = useCallback(
    (categoryId: string): boolean => {
      return categories.some((c) => c.parentId === categoryId);
    },
    [categories],
  );

  const getCategoryById = useCallback(
    (id: string): FlatCategory | undefined => {
      return categories.find((c) => c.id === id);
    },
    [categories],
  );

  const handleAddTopLevel = () => {
    setEditingCategory(null);
    setParentCategoryId(undefined);
    setFormData({
      name: "",
      slug: "",
      description: "",
      color: RGBA_COLOR_OPTIONS[3]!.value as string,
    });
    setFormOpen(true);
  };

  const handleAddChild = (node: TreeNode) => {
    setEditingCategory(null);
    setParentCategoryId(node.id);
    setFormData({
      name: "",
      slug: "",
      description: "",
      color: RGBA_COLOR_OPTIONS[3]!.value as string,
    });
    setFormOpen(true);
  };

  const handleEdit = (node: TreeNode) => {
    const category = getCategoryById(node.id);
    if (!category) return;
    setEditingCategory({
      name: category.name,
      slug: category.slug,
      description: category.description,
      color: category.color,
    });
    setFormData({
      name: category.name,
      slug: category.slug,
      description: category.description,
      color: category.color,
    });
    setParentCategoryId(undefined);
    setFormOpen(true);
  };

  const handleDelete = (node: TreeNode) => {
    const category = getCategoryById(node.id);
    if (!category) return;
    setDeletingCategory(category);
    setDeleteError(null);
    setDeleteConfirmOpen(true);
  };

  const handleFormSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      if (editingCategory) {
        const category = categories.find(
          (c) => c.name === editingCategory.name,
        );
        if (category) {
          await updateTagCategory(category.id, formData);
        }
      } else {
        await createTagCategory({
          ...formData,
          parentId: parentCategoryId,
        } as unknown as Parameters<typeof createTagCategory>[0]);
      }
      await loadCategories();
      onCategoriesChange();
      setFormOpen(false);
    } catch (error) {
      console.error("Failed to save category:", error);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteConfirm = async () => {
    if (!deletingCategory) return;
    setDeleteConfirming(true);
    setDeleteError(null);
    try {
      if (hasChildren(deletingCategory.id)) {
        setDeleteError("该分类下有子分类，无法删除");
        setDeleteConfirming(false);
        return;
      }
      await deleteTagCategory(deletingCategory.id);
      await loadCategories();
      onCategoriesChange();
      if (selectedCategoryId === deletingCategory.id) {
        onCategorySelect(null);
      }
    } catch (error) {
      console.error("Failed to delete category:", error);
      setDeleteError("删除失败，请重试");
    } finally {
      setDeleteConfirming(false);
      setDeleteConfirmOpen(false);
      setDeletingCategory(null);
    }
  };

  const treeData: FlatNode[] = categories.map((cat) => ({
    id: cat.id,
    name: cat.name,
    parentId: cat.parentId,
    color: getColorValue(cat.color),
  }));

  const actions: TreeAction[] = [
    {
      id: "add",
      label: "添加子分类",
      icon: <Plus className="h-3 w-3" />,
      onClick: (node) => handleAddChild(node),
    },
    {
      id: "edit",
      label: "编辑",
      icon: <Pencil className="h-3 w-3" />,
      onClick: (node) => handleEdit(node),
    },
    {
      id: "delete",
      label: "删除",
      icon: <Trash2 className="h-3 w-3" />,
      onClick: (node) => handleDelete(node),
      destructive: true,
    },
  ];

  const renderCategoryNode = (node: TreeNode) => (
    <span className="flex-1 truncate">{node.label}</span>
  );

  return (
    <div className="h-full flex flex-col">
      <TreeSidebar
        data={treeData}
        selectedId={selectedCategoryId}
        onSelect={(id) => onCategorySelect(id)}
        actions={actions}
        renderNode={renderCategoryNode}
        onAddTopLevel={handleAddTopLevel}
        loading={loading}
        collapsible
        searchPlaceholder="搜索分类..."
        allLabel="全部标签"
        emptyMessage="暂无分类，请先创建分类"
        noResultsMessage="无匹配结果"
        getLabel={(node) => node.name}
        expandedWidthClassName="w-70"
        collapsedWidthClassName="w-16"
        className="h-full"
      />

      <CategoryForm
        open={formOpen}
        editingCategory={editingCategory}
        formData={formData}
        onSubmit={handleFormSubmit}
        onOpenChange={setFormOpen}
        onDataChange={setFormData}
        submitting={submitting}
      />

      <Confirm
        open={deleteConfirmOpen}
        onOpenChange={(open) => !open && setDeleteConfirmOpen(false)}
        title="确认删除"
        description={
          deleteError
            ? deleteError
            : deletingCategory
              ? `确定要删除分类 "${deletingCategory.name}" 吗？此操作无法撤销。`
              : undefined
        }
        confirmText={deleteConfirming ? "删除中..." : "删除"}
        confirmVariant="destructive"
        onConfirm={handleDeleteConfirm}
        confirmDisabled={deleteConfirming || !!deleteError}
      />
    </div>
  );
}
