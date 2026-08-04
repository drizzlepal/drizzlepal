"use client";

import { useState, useEffect, useMemo } from "react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import {
  TreeSelectMultiple,
  type TreeNodeData,
} from "@workspace/ui/components/tree-select-multiple";
import type { ResourceType, TagCategory, Tag } from "@/lib/models";
import { fetchTagCategories, fetchTags } from "@/lib/tag-api";
import { getColorValue } from "@workspace/ui/lib/color-utils";

interface ResourceFormProps {
  open: boolean;
  isEditing: boolean;
  formData: {
    name: string;
    type: ResourceType;
    referenceId: string;
    referenceIds: string[];
  };
  onSubmit: (e: React.FormEvent) => void;
  onOpenChange: (open: boolean) => void;
  onDataChange: (data: {
    name: string;
    type: ResourceType;
    referenceId: string;
    referenceIds: string[];
  }) => void;
  submitting: boolean;
}

export function ResourceForm({
  open,
  isEditing,
  formData,
  onSubmit,
  onOpenChange,
  onDataChange,
  submitting,
}: ResourceFormProps) {
  const [categories, setCategories] = useState<TagCategory[]>([]);
  const [tags, setTags] = useState<Tag[]>([]);

  useEffect(() => {
    const loadData = async () => {
      try {
        const [catRes, tagRes] = await Promise.all([
          fetchTagCategories({ pageSize: 100 }),
          fetchTags({ pageSize: 500 }),
        ]);
        setCategories(catRes.data as TagCategory[]);
        setTags(tagRes.data as Tag[]);
      } catch (error) {
        console.error("Failed to load options:", error);
      }
    };
    if (open) {
      loadData();
    }
  }, [open]);

  // Build tree data for multi-select
  const treeData = useMemo((): TreeNodeData[] => {
    const categoryData = categories.map((cat) => ({
      id: cat.id,
      name: cat.name,
      parentId: cat.parentId,
      color: getColorValue(cat.color),
      data: { tagId: cat.id, isCategory: true },
    }));

    // Only show tags with categoryId
    const tagData = tags
      .filter((tag) => tag.categoryId)
      .map((tag) => ({
        id: `tag-${tag.id}`,
        name: tag.name,
        parentId: tag.categoryId,
        color: getColorValue(tag.color),
        data: { tagId: tag.id, isCategory: false },
      }));

    return [...categoryData, ...tagData];
  }, [categories, tags]);

  // Get selected names for display
  const selectedNames = useMemo(() => {
    if (formData.referenceIds.length === 0) return "";
    return formData.referenceIds
      .map((id) => {
        const node = treeData.find((n) => n.id === id);
        return node?.name || "";
      })
      .filter(Boolean)
      .join(", ");
  }, [formData.referenceIds, treeData]);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-md" closeOnOverlayClick={false}>
        <DialogHeader>
          <DialogTitle>
            {isEditing ? "编辑资源" : "新建资源"}
          </DialogTitle>
        </DialogHeader>
        <form onSubmit={onSubmit} className="space-y-4">
          <div>
            <label className="text-sm font-medium mb-1 block">资源名称</label>
            <Input
              value={formData.name}
              onChange={(e) =>
                onDataChange({ ...formData, name: e.target.value })
              }
              placeholder="请输入资源名称"
              required
            />
          </div>

          <div>
            <label className="text-sm font-medium mb-1 block">
              关联标签/类别
            </label>
            <TreeSelectMultiple
              data={treeData}
              value={formData.referenceIds}
              onValueChange={(ids) =>
                onDataChange({
                  ...formData,
                  referenceIds: ids,
                  // Keep backward compatibility - use first selected as referenceId
                  referenceId: ids[0] || "",
                })
              }
              placeholder="选择标签或类别（可多选）"
              getLabel={(node) => node.name}
            />
            {selectedNames && (
              <p className="text-xs text-muted-foreground mt-1">
                已选: {selectedNames}
              </p>
            )}
          </div>

          <div className="flex justify-end gap-2 pt-4">
            <Button
              type="button"
              variant="outline"
              onClick={() => onOpenChange(false)}
            >
              取消
            </Button>
            <Button type="submit" disabled={submitting}>
              {submitting ? "保存中..." : isEditing ? "保存" : "创建"}
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
