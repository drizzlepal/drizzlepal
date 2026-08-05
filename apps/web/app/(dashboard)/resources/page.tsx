"use client";

import { useState, useEffect, useCallback } from "react";
import { DataTable } from "@workspace/ui/components/data-table";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Confirm } from "@workspace/ui/components/confirm";
import { Plus } from "lucide-react";
import {
  fetchResources,
  createResource,
  updateResource,
  deleteResource,
} from "@/lib/resource-api";
import type { Resource, ResourceType, TagCategory, Tag } from "@/lib/models";
import { fetchTagCategories, fetchTags } from "@/lib/tag-api";
import { getColorValue } from "@workspace/ui/lib/color-utils";
import { ResourceForm } from "./components/resource-form";
import {
  createResourceColumns,
  createResourceRowActions,
} from "./components/resource-table";
import {
  TreeSidebar,
  type FlatNode,
  type TreeNode,
} from "@workspace/ui/components/tree-sidebar";
import { toast } from "@workspace/ui/lib/sonner";

export default function ResourcesPage() {
  const [resources, setResources] = useState<Resource[]>([]);
  const [loading, setLoading] = useState(true);
  const [keyword, setKeyword] = useState("");
  const [typeFilter] = useState<ResourceType | "all">("all");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [total, setTotal] = useState(0);

  // Tag tree state
  const [tagTreeData, setTagTreeData] = useState<FlatNode[]>([]);
  const [selectedTagId, setSelectedTagId] = useState<string | null>(null);
  const [selectedIsCategory, setSelectedIsCategory] = useState<boolean | null>(
    null
  );

  // Categories and tags for column display
  const [categories, setCategories] = useState<TagCategory[]>([]);
  const [tags, setTags] = useState<Tag[]>([]);

  // Form state
  const [formOpen, setFormOpen] = useState(false);
  const [isEditing, setIsEditing] = useState(false);
  const [editingResource, setEditingResource] = useState<Resource | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [formData, setFormData] = useState<{
    name: string;
    type: ResourceType;
    referenceId: string;
    referenceIds: string[];
  }>({
    name: "",
    type: "category",
    referenceId: "",
    referenceIds: [],
  });

  // Delete confirm state
  const [deleteConfirmOpen, setDeleteConfirmOpen] = useState(false);
  const [deletingResource, setDeletingResource] = useState<Resource | null>(
    null,
  );
  const [deleteConfirming, setDeleteConfirming] = useState(false);

  // Load tag tree data
  const loadTagTree = useCallback(async () => {
    try {
      const [categoriesRes, tagsRes] = await Promise.all([
        fetchTagCategories({}),
        fetchTags({}),
      ]);

      // Map categories with color and data
      const categoryData = ((categoriesRes.data || []) as TagCategory[]).map(
        (cat) => ({
          id: cat.id,
          name: cat.name,
          parentId: cat.parentId,
          color: getColorValue(cat.color),
          data: { tagId: cat.id, isCategory: true },
        })
      );


      // Only show tags that have a categoryId
      const tagData = ((tagsRes.data || []) as Tag[])
        .filter((tag) => tag.categoryId)
        .map((tag) => ({
          id: `tag-${tag.id}`,
          name: tag.name,
          parentId: tag.categoryId,
          color: getColorValue(tag.color),
          data: { tagId: tag.id, isCategory: false },
        }));

      // Combine all categories and tags
      setTagTreeData([...categoryData, ...tagData]);

      // Store raw categories and tags for column display


      
      // Store raw categories and tags for column display
      setCategories((categoriesRes.data || []) as TagCategory[]);
      setTags((tagsRes.data || []) as Tag[]);
    } catch (error) {
      console.error("Failed to fetch tags:", error);
    }
  }, []);

  useEffect(() => {
    loadTagTree();
  }, [loadTagTree]);

  // Load resources
  const loadResources = useCallback(async () => {
    setLoading(true);
    try {
      const response = await fetchResources({
        keyword: keyword || undefined,
        type: typeFilter,
        tagId: selectedTagId || undefined,
        isCategory: selectedIsCategory ?? undefined,
        page,
        pageSize,
      });
      setResources(response.data);
      setTotal(response.total);
    } catch (error) {
      console.error("Failed to fetch resources:", error);
    } finally {
      setLoading(false);
    }
  }, [keyword, typeFilter, selectedTagId, selectedIsCategory, page, pageSize]);

  useEffect(() => {
    loadResources();
  }, [loadResources]);

  // Handle tree node selection
  const handleTagSelect = (id: string | null, node?: TreeNode) => {
    setSelectedTagId(id);
    const nodeData = node?.data as
      | { tagId?: string; isCategory?: boolean }
      | undefined;
    setSelectedIsCategory(node ? (nodeData?.isCategory ?? false) : null);
    setPage(1);
  };

  // Form handlers
  const handleCreate = () => {
    setIsEditing(false);
    setEditingResource(null);
    setFormData({
      name: "",
      type: "category",
      referenceId: "",
      referenceIds: [],
    });
    setFormOpen(true);
  };

  const handleEdit = (resource: Resource) => {
    setIsEditing(true);
    setEditingResource(resource);
    const refIds = resource.referenceIds?.length
      ? resource.referenceIds
      : resource.referenceId
        ? [resource.referenceId]
        : [];
    setFormData({
      name: resource.name,
      type: resource.type,
      referenceId: resource.referenceId,
      referenceIds: refIds,
    });
    setFormOpen(true);
  };

  const handleFormSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      if (isEditing) {
        if (!editingResource) return;
        await updateResource(editingResource.id, formData);
        toast.success("资源已更新");
      } else {
        await createResource(formData);
        toast.success("资源已创建");
      }
      await loadResources();
      setFormOpen(false);
      setEditingResource(null);
    } catch (error) {
      console.error("Failed to save resource:", error);
      toast.error("保存资源失败");
    } finally {
      setSubmitting(false);
    }
  };

  // Delete handlers
  const handleDelete = (resource: Resource) => {
    setDeletingResource(resource);
    setDeleteConfirmOpen(true);
  };

  const handleDeleteConfirm = async () => {
    if (!deletingResource) return;
    setDeleteConfirming(true);
    try {
      await deleteResource(deletingResource.id);
      await loadResources();
      toast.success("资源已删除");
    } catch (error) {
      console.error("Failed to delete resource:", error);
      toast.error("删除资源失败");
    } finally {
      setDeleteConfirming(false);
      setDeleteConfirmOpen(false);
      setDeletingResource(null);
    }
  };

  return (
    <div className="flex h-full gap-4">
      {/* Left sidebar - Tag Tree */}
      <div className="shrink-0">
        <TreeSidebar
          data={tagTreeData}
          selectedId={selectedTagId}
          onSelect={handleTagSelect}
          collapsible
          showAllOption={true}
          allLabel="全部资源"
          searchPlaceholder="搜索标签..."
          emptyMessage="暂无标签"
          noResultsMessage="无匹配标签"
          getLabel={(node) => node.name}
          isTreeData={false}
          expandedWidthClassName="w-64"
          collapsedWidthClassName="w-16"
          className="rounded-lg border"
        />
      </div>

      {/* Right - DataTable */}
      <div className="flex-1 min-w-0">
        <DataTable
          description="管理系统资源，关联标签或类别"
          data={resources}
          loading={loading}
          total={total}
          page={page}
          pageSize={pageSize}
          onPageChange={setPage}
          onPageSizeChange={setPageSize}
          onRefresh={loadResources}
          columns={createResourceColumns(categories, tags)}
          actions={
            <Button onClick={handleCreate}>
              <Plus className="w-4 h-4 mr-1" />
              新建资源
            </Button>
          }
          filters={
            <div className="flex gap-2">
              <Input
                placeholder="搜索资源..."
                value={keyword}
                onChange={(e) => {
                  setKeyword(e.target.value);
                  setPage(1);
                }}
                className="w-52"
              />
            </div>
          }
          rowActions={createResourceRowActions(handleEdit, handleDelete)}
        />
      </div>

      <ResourceForm
        open={formOpen}
        isEditing={isEditing}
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
          deletingResource
            ? `确定要删除资源 "${deletingResource.name}" 吗？此操作无法撤销。`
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
