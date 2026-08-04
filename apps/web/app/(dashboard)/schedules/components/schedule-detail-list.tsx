"use client";

import { useState, useEffect, useMemo, useCallback } from "react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import { DataTable, type DataTableColumn } from "@workspace/ui/components/data-table";
import { Badge } from "@workspace/ui/components/badge";
import { Plus, Pencil, Trash2 } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import type { ScheduleDetail } from "@/lib/schedule-api";
import {
  fetchScheduleDetails,
  createScheduleDetail,
  updateScheduleDetail,
  deleteScheduleDetail,
} from "@/lib/schedule-api";
import type { Tag, TagCategory } from "@/lib/models";

interface ScheduleDetailListProps {
  scheduleId: string;
  /** 从父组件传入的分类数据，避免重复请求 */
  categories?: TagCategory[];
  /** 从父组件传入的标签数据，避免重复请求 */
  tags?: Tag[];
}

export function ScheduleDetailList({
  scheduleId,
  categories: propCategories,
  tags: propTags,
}: ScheduleDetailListProps) {
  const [details, setDetails] = useState<ScheduleDetail[]>([]);
  const [loading, setLoading] = useState(true);
  const [statusTags, setStatusTags] = useState<Tag[]>([]);

  // 使用从父组件传入的分类数据，如果没有则使用空的
  const categories = useMemo(() => propCategories ?? [], [propCategories]);

  // Pagination state
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [total, setTotal] = useState(0);

  // Form state
  const [formOpen, setFormOpen] = useState(false);
  const [editingDetail, setEditingDetail] = useState<ScheduleDetail | null>(null);
  const [formData, setFormData] = useState({
    title: "",
    description: "",
    statusTagId: "",
  });
  const [errors, setErrors] = useState<{ title?: string; statusTagId?: string }>({});

  // 使用从父组件传入的分类数据获取状态标签
  useEffect(() => {
    const statusCategory = categories.find((cat) => cat.slug === "日程状态");
    if (statusCategory && propTags && propTags.length > 0) {
      const filtered = propTags.filter((tag) => tag.categoryId === statusCategory.id);
      setStatusTags(filtered);
    }
  }, [categories, propTags]);

  const loadDetails = useCallback(async () => {
    try {
      setLoading(true);
      const data = await fetchScheduleDetails(scheduleId);
      setDetails(data);
      setTotal(data.length);
    } catch (error) {
      console.error("Failed to load details:", error);
    } finally {
      setLoading(false);
    }
  }, [scheduleId]);

  useEffect(() => {
    loadDetails();
  }, [loadDetails, page, pageSize]);

  const handleSubmit = async () => {
    const newErrors: { title?: string; statusTagId?: string } = {};
    if (!formData.title.trim()) {
      newErrors.title = "标题不能为空";
    }
    if (!formData.statusTagId) {
      newErrors.statusTagId = "状态不能为空";
    }
    if (Object.keys(newErrors).length > 0) {
      setErrors(newErrors);
      return;
    }
    setErrors({});

    try {
      if (editingDetail) {
        await updateScheduleDetail(scheduleId, editingDetail.id, {
          title: formData.title,
          description: formData.description || undefined,
          statusTagId: formData.statusTagId || undefined,
        });
        toast.success("日程明细已更新");
      } else {
        await createScheduleDetail(scheduleId, {
          title: formData.title,
          description: formData.description || undefined,
          statusTagId: formData.statusTagId || undefined,
        });
        toast.success("日程明细已创建");
      }
      setFormOpen(false);
      setEditingDetail(null);
      setFormData({ title: "", description: "", statusTagId: "" });
      loadDetails();
    } catch {
      toast.error("操作失败");
    }
  };

  const handleDelete = async (detailId: string) => {
    try {
      await deleteScheduleDetail(scheduleId, detailId);
      toast.success("日程明细已删除");
      loadDetails();
    } catch {
      toast.error("删除失败");
    }
  };

  const openEditForm = (detail: ScheduleDetail) => {
    setEditingDetail(detail);
    setFormData({
      title: detail.title,
      description: detail.description || "",
      statusTagId: detail.statusTagId || "",
    });
    setFormOpen(true);
  };

  const openNewForm = () => {
    setEditingDetail(null);
    setFormData({ title: "", description: "", statusTagId: "" });
    setFormOpen(true);
  };

  const getStatusTag = (tagId?: string) => {
    if (!tagId) return null;
    return statusTags.find((t) => t.id === tagId);
  };

  const columns: DataTableColumn<ScheduleDetail>[] = [
    {
      key: "title",
      header: "标题",
      render: (item) => (
        <div>
          <div className="font-medium">{item.title}</div>
          {item.description && (
            <div className="text-sm text-muted-foreground">{item.description}</div>
          )}
        </div>
      ),
    },
    {
      key: "status",
      header: "状态",
      width: "w-24",
      render: (item) => {
        const statusTag = getStatusTag(item.statusTagId);
        if (!statusTag) return null;
        return (
          <Badge
            variant="outline"
            style={{
              backgroundColor: `${statusTag.color}20`,
              borderColor: statusTag.color,
              color: statusTag.color,
            }}
          >
            {statusTag.name}
          </Badge>
        );
      },
    },
  ];

  const renderRowActions = (item: ScheduleDetail) => (
    <div className="flex items-center gap-1">
      <Button size="icon" variant="ghost" onClick={() => openEditForm(item)}>
        <Pencil className="w-4 h-4" />
      </Button>
      <Button size="icon" variant="ghost" onClick={() => handleDelete(item.id)}>
        <Trash2 className="w-4 h-4 text-destructive" />
      </Button>
    </div>
  );

  return (
    <div className="space-y-4">
      {formOpen && (
        <div className="p-4 border rounded-lg bg-muted/50 space-y-3">
          <div>
            <Input
              placeholder="明细标题"
              value={formData.title}
              onChange={(e) => {
                setFormData((prev) => ({ ...prev, title: e.target.value }));
                if (errors.title) setErrors((prev) => ({ ...prev, title: undefined }));
              }}
            />
            {errors.title && <p className="text-sm text-destructive mt-1">{errors.title}</p>}
          </div>
          <Input
            placeholder="描述（可选）"
            value={formData.description}
            onChange={(e) =>
              setFormData((prev) => ({ ...prev, description: e.target.value }))
            }
          />
          <div>
            <Select
              value={formData.statusTagId}
              onValueChange={(value) => {
                setFormData((prev) => ({ ...prev, statusTagId: value }));
                if (errors.statusTagId) setErrors((prev) => ({ ...prev, statusTagId: undefined }));
              }}
            >
              <SelectTrigger>
                <SelectValue placeholder="选择状态" />
              </SelectTrigger>
            <SelectContent>
              {statusTags.map((tag) => (
                <SelectItem key={tag.id} value={tag.id}>
                  <div className="flex items-center gap-2">
                    <div
                      className="w-3 h-3 rounded-full"
                      style={{ backgroundColor: tag.color || "#888" }}
                    />
                    {tag.name}
                  </div>
                </SelectItem>
              ))}
              {statusTags.length === 0 && (
                <>
                  <SelectItem value="pending">待确认</SelectItem>
                  <SelectItem value="confirmed">已确认</SelectItem>
                  <SelectItem value="cancelled">已取消</SelectItem>
                  <SelectItem value="completed">已完成</SelectItem>
                </>
              )}
            </SelectContent>
            </Select>
            {errors.statusTagId && <p className="text-sm text-destructive mt-1">{errors.statusTagId}</p>}
          </div>
          <div className="flex gap-2">
            <Button size="sm" onClick={handleSubmit}>
              {editingDetail ? "保存" : "创建"}
            </Button>
            <Button size="sm" variant="outline" onClick={() => setFormOpen(false)}>
              取消
            </Button>
          </div>
        </div>
      )}

      <DataTable
        data={details}
        columns={columns}
        loading={loading}
        total={total}
        page={page}
        pageSize={pageSize}
        onPageChange={setPage}
        onPageSizeChange={setPageSize}
        onRefresh={loadDetails}
        rowActions={renderRowActions}
        actions={
          <Button size="sm" onClick={openNewForm}>
            <Plus className="w-4 h-4 mr-1" />
            添加明细
          </Button>
        }
        emptyContent={<div className="text-center py-4 text-muted-foreground">暂无明细</div>}
      />
    </div>
  );
}
