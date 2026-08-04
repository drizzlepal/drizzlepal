"use client";

import { useState, useEffect, useCallback } from "react";
import { DataTable } from "@workspace/ui/components/data-table";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Confirm } from "@workspace/ui/components/confirm";
import { Plus, FolderOpen } from "lucide-react";
import {
  fetchTags,
  fetchTagCategories,
  createTag,
  updateTag,
  deleteTag,
  TagCategory,
} from "@/lib/tag-api";
import { RGBA_COLOR_OPTIONS } from "@workspace/ui/lib/color-utils";
import { TagForm } from "./components/tag-form";
import { CategoryTreeSidebar } from "./components/category-tree-sidebar";
import { tagColumns, createTagRowActions, Tag } from "./components/tag-table";

export default function TagsPage() {
  const [tags, setTags] = useState<Tag[]>([]);
  const [loading, setLoading] = useState(true);
  const [keyword, setKeyword] = useState("");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [total, setTotal] = useState(0);

  // Category state
  const [categories, setCategories] = useState<TagCategory[]>([]);
  const [selectedCategoryId, setSelectedCategoryId] = useState<string | null>(
    null,
  );

  // Form state
  const [formOpen, setFormOpen] = useState(false);
  const [editingTag, setEditingTag] = useState<Tag | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [formData, setFormData] = useState({
    name: "",
    slug: "",
    categoryId: "",
    color: RGBA_COLOR_OPTIONS[3]!.value as string,
  });

  // Delete confirm state
  const [deleteConfirmOpen, setDeleteConfirmOpen] = useState(false);
  const [deletingTag, setDeletingTag] = useState<Tag | null>(null);
  const [deleteConfirming, setDeleteConfirming] = useState(false);

  // Load tags with category filter
  const loadTags = useCallback(async () => {
    setLoading(true);
    try {
      const response = await fetchTags({
        keyword: keyword || undefined,
        categoryId: selectedCategoryId || undefined,
        page,
        pageSize,
      });

      setTags(response.data as Tag[]);
      setTotal(response.total);
    } catch (error) {
      console.error("Failed to fetch tags:", error);
    } finally {
      setLoading(false);
    }
  }, [keyword, page, pageSize, selectedCategoryId]);

  // Load categories
  const loadCategories = useCallback(async () => {
    try {
      const response = await fetchTagCategories({});
      setCategories(response.data as TagCategory[]);
    } catch (error) {
      console.error("Failed to fetch categories:", error);
    }
  }, []);

  useEffect(() => {
    loadTags();
  }, [loadTags]);

  useEffect(() => {
    loadCategories();
  }, [loadCategories]);

  // Handle category selection from sidebar
  const handleCategorySelect = (categoryId: string | null) => {
    setSelectedCategoryId(categoryId);
    setPage(1);
  };

  // Handle categories change (after CRUD)
  const handleCategoriesChange = () => {
    loadCategories();
    loadTags();
  };

  // Get category path for display
  const getCategoryPath = (categoryId: string): string => {
    const path: string[] = [];
    let current = categories.find((c) => c.id === categoryId);
    while (current) {
      path.unshift(current.name);
      current = current.parentId
        ? categories.find((c) => c.id === current!.parentId)
        : undefined;
    }
    return path.join(" > ");
  };

  // Form handlers
  const handleCreate = () => {
    setEditingTag(null);
    setFormData({
      name: "",
      slug: "",
      categoryId: selectedCategoryId || "",
      color: RGBA_COLOR_OPTIONS[3]!.value as string,
    });
    setFormOpen(true);
  };

  const handleEdit = (tag: Tag) => {
    setEditingTag(tag);
    setFormData({
      name: tag.name,
      slug: tag.slug,
      categoryId: tag.categoryId,
      color: tag.color,
    });
    setFormOpen(true);
  };

  const handleFormSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const category = categories.find((c) => c.id === formData.categoryId);
      if (editingTag) {
        await updateTag(editingTag.id, {
          ...formData,
          categoryName: category?.name || "",
        });
      } else {
        await createTag({
          ...formData,
          categoryName: category?.name || "",
        });
      }
      await loadTags();
      setFormOpen(false);
    } catch (error) {
      console.error("Failed to save tag:", error);
    } finally {
      setSubmitting(false);
    }
  };

  // Delete handlers
  const handleDelete = (tag: Tag) => {
    setDeletingTag(tag);
    setDeleteConfirmOpen(true);
  };

  const handleDeleteConfirm = async () => {
    if (!deletingTag) return;
    setDeleteConfirming(true);
    try {
      await deleteTag(deletingTag.id);
      await loadTags();
    } catch (error) {
      console.error("Failed to delete tag:", error);
    } finally {
      setDeleteConfirming(false);
      setDeleteConfirmOpen(false);
      setDeletingTag(null);
    }
  };

  // Category options for tag form
  const categoryOptions = categories.map((c) => ({
    value: c.id,
    label: c.name,
  }));

  // Current filter display
  const currentFilterDisplay = selectedCategoryId
    ? getCategoryPath(selectedCategoryId)
    : null;

  return (
    <div className="flex h-[calc(100vh-4rem)]">
      {/* Left Sidebar - Category Tree */}
      <div className="w-70 shrink-0 bg-background border-r">
        <CategoryTreeSidebar
          selectedCategoryId={selectedCategoryId}
          onCategorySelect={handleCategorySelect}
          onCategoriesChange={handleCategoriesChange}
        />
      </div>

      {/* Right Side - Tag Table */}
      <div className="flex-1 overflow-hidden ml-8">
        <DataTable
          description={
            currentFilterDisplay
              ? `当前筛选: ${currentFilterDisplay}`
              : "管理具体的标签内容"
          }
          data={tags}
          loading={loading}
          total={total}
          page={page}
          pageSize={pageSize}
          onPageChange={setPage}
          onPageSizeChange={(size) => {
            setPageSize(size);
            setPage(1);
          }}
          onRefresh={loadTags}
          columns={tagColumns}
          actions={
            <Button onClick={handleCreate}>
              <Plus className="w-4 h-4 mr-1" />
              新建标签
            </Button>
          }
          filters={
            <>
              <Input
                placeholder="搜索标签..."
                value={keyword}
                onChange={(e) => {
                  setKeyword(e.target.value);
                  setPage(1);
                }}
                className="w-52"
              />
              {selectedCategoryId && (
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => setSelectedCategoryId(null)}
                >
                  <FolderOpen className="w-4 h-4 mr-1" />
                  清除筛选
                </Button>
              )}
            </>
          }
          rowActions={createTagRowActions(handleEdit, handleDelete)}
        />
      </div>

      <TagForm
        open={formOpen}
        editingTag={editingTag}
        formData={formData}
        onSubmit={handleFormSubmit}
        onOpenChange={setFormOpen}
        onDataChange={setFormData}
        submitting={submitting}
        categories={categoryOptions}
      />

      <Confirm
        open={deleteConfirmOpen}
        onOpenChange={(open) => !open && setDeleteConfirmOpen(false)}
        title="确认删除"
        description={
          deletingTag
            ? `确定要删除标签 "${deletingTag.name}" 吗？此操作无法撤销。`
            : undefined
        }
        confirmText={deleteConfirming ? "删除中..." : "删除"}
        confirmVariant="destructive"
        onConfirm={handleDeleteConfirm}
        confirmDisabled={deleteConfirming}
      />
    </div>
  );
}
