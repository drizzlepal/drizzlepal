"use client";

import { useState } from "react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import type { Schedule } from "@/lib/schedule-api";
import { ScheduleTagTreeSelect } from "@/components/schedule-tag-tree-select";

interface ScheduleFormProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  onSubmit: (
    schedule: Omit<Schedule, "id" | "createdAt" | "updatedAt">,
  ) => void;
  schedule?: Schedule | null;
}

export function ScheduleForm({
  open,
  onOpenChange,
  onSubmit,
  schedule,
}: ScheduleFormProps) {
  const isEdit = !!schedule;

  const [formData, setFormData] = useState({
    title: "",
    description: "",
    startTime: "",
    endTime: "",
    location: "",
    statusTagId: "" as string,
    priorityTagId: "" as string,
    tagIds: [] as string[],
  });

  const [loading, setLoading] = useState(false);

  function formatDateTimeForInput(date: Date): string {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    const hours = String(date.getHours()).padStart(2, "0");
    const minutes = String(date.getMinutes()).padStart(2, "0");
    return `${year}-${month}-${day}T${hours}:${minutes}`;
  }

  // 处理新建/编辑时的表单初始化
  const handleOpenChange = (newOpen: boolean) => {
    if (!newOpen) {
      // 关闭时重置表单
      setFormData({
        title: "",
        description: "",
        startTime: "",
        endTime: "",
        location: "",
        statusTagId: "" as string,
        priorityTagId: "" as string,
        tagIds: [] as string[],
      });
    } else if (schedule) {
      // 编辑模式：填充已有数据
      setFormData({
        title: schedule.title,
        description: schedule.description,
        startTime: formatDateTimeForInput(new Date(schedule.startTime)),
        endTime: formatDateTimeForInput(new Date(schedule.endTime)),
        location: schedule.location,
        statusTagId: schedule.statusTagId || "",
        priorityTagId: schedule.priorityTagId || "",
        tagIds: schedule.tagIds || [],
      });
    } else {
      // 新建模式：设置默认值
      const now = new Date();
      const later = new Date(now.getTime() + 60 * 60 * 1000);

      setFormData({
        title: "",
        description: "",
        startTime: formatDateTimeForInput(now),
        endTime: formatDateTimeForInput(later),
        location: "",
        statusTagId: "",
        priorityTagId: "",
        tagIds: [],
      });
    }
    onOpenChange(newOpen);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);

    try {
      const startTime = new Date(formData.startTime);
      const endTime = new Date(formData.endTime);

      onSubmit({
        title: formData.title,
        description: formData.description,
        startTime,
        endTime,
        location: formData.location,
        statusTagId: formData.statusTagId || undefined,
        priorityTagId: formData.priorityTagId || undefined,
        tagIds: formData.tagIds,
      });
      onOpenChange(false);
    } finally {
      setLoading(false);
    }
  };

  const handleChange = (field: string, value: string | string[]) => {
    setFormData((prev) => ({ ...prev, [field]: value }));
  };

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogContent className="sm:max-w-lg" closeOnOverlayClick={false}>
        <DialogHeader>
          <DialogTitle>{isEdit ? "编辑日程" : "新建日程"}</DialogTitle>
          <DialogDescription>
            {isEdit ? "修改日程信息" : "创建一个新的日程安排"}
          </DialogDescription>
        </DialogHeader>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-2">
            <label htmlFor="title" className="text-sm font-medium">
              标题 <span className="text-destructive">*</span>
            </label>
            <Input
              id="title"
              value={formData.title}
              onChange={(e) => handleChange("title", e.target.value)}
              placeholder="请输入日程标题"
              required
            />
          </div>

          <div className="space-y-2">
            <label htmlFor="description" className="text-sm font-medium">
              描述
            </label>
            <Input
              id="description"
              value={formData.description}
              onChange={(e) => handleChange("description", e.target.value)}
              placeholder="请输入日程描述"
            />
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <label htmlFor="startTime" className="text-sm font-medium">
                开始时间 <span className="text-destructive">*</span>
              </label>
              <Input
                id="startTime"
                type="datetime-local"
                value={formData.startTime}
                onChange={(e) => handleChange("startTime", e.target.value)}
                required
              />
            </div>

            <div className="space-y-2">
              <label htmlFor="endTime" className="text-sm font-medium">
                结束时间 <span className="text-destructive">*</span>
              </label>
              <Input
                id="endTime"
                type="datetime-local"
                value={formData.endTime}
                onChange={(e) => handleChange("endTime", e.target.value)}
                required
              />
            </div>
          </div>

          <div className="space-y-2">
            <label htmlFor="location" className="text-sm font-medium">
              地点
            </label>
            <Input
              id="location"
              value={formData.location}
              onChange={(e) => handleChange("location", e.target.value)}
              placeholder="请输入地点"
            />
          </div>

          <div className="space-y-2">
            <label className="text-sm font-medium">标签</label>
            <ScheduleTagTreeSelect
              value={formData.tagIds}
              onChange={(ids) => handleChange("tagIds", ids)}
              placeholder="选择标签或类别（可多选）"
              disabled={loading}
              // 编辑日程时直接加载完整标签树，提升用户体验
              lazyLoad={isEdit ? false : true}
            />
          </div>

          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={() => onOpenChange(false)}
            >
              取消
            </Button>
            <Button type="submit" disabled={loading}>
              {loading ? "保存中..." : isEdit ? "保存修改" : "创建日程"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
