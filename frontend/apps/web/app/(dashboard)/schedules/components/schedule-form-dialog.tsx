"use client";

import { Checkbox } from "@workspace/ui/components/checkbox";
import { DateTimePicker } from "@workspace/ui/components/date-time-picker";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import { Textarea } from "@workspace/ui/components/textarea";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import { TreeSelectMultiple } from "@workspace/ui/components/tree-select-multiple";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import { SCHEDULE_PRIORITIES, SCHEDULE_PRIORITY_LABELS, SCHEDULE_STATUSES, SCHEDULE_STATUS_LABELS } from "@workspace/domains-schedule/domain";
import type { Schedule } from "@workspace/domains-schedule/domain";
import type { ScheduleFormState } from "@workspace/domains-schedule/application";

interface ScheduleFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: Schedule | null;
  form: ScheduleFormState;
  onFormChange: (next: ScheduleFormState) => void;
  saving: boolean;
  canSubmit: boolean;
  onSave: () => void;
  tagTree?: TreeNodeData[];
}

export function ScheduleFormDialog({
  open,
  onOpenChange,
  editing,
  form,
  onFormChange,
  saving,
  canSubmit,
  onSave,
  tagTree,
}: ScheduleFormDialogProps) {
  const update = <K extends keyof ScheduleFormState>(
    key: K,
    value: ScheduleFormState[K],
  ) => onFormChange({ ...form, [key]: value });

  const timeInvalid =
    form.startTime &&
    form.endTime &&
    form.endTime.getTime() < form.startTime.getTime();

  const selectedTagIds = form.tagIds.map((id) => `tag:${id}`);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑日程" : "新建日程"}</DialogTitle>
          <DialogDescription>
            {editing
              ? `修改日程「${editing.title}」的时间、地点与状态`
              : "创建一条新的日程，支持全天与优先级设置"}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="schedule-title">
              标题
            </label>
            <Input
              id="schedule-title"
              placeholder="例如：产品评审会议"
              value={form.title}
              onChange={(event) => update("title", event.target.value)}
            />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <label className="text-sm font-medium">开始时间</label>
              <DateTimePicker
                className="h-10 w-full"
                value={form.startTime}
                onValueChange={(value) => update("startTime", value)}
                dateFormat="yyyy-MM-dd HH:mm"
              />
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium">结束时间</label>
              <DateTimePicker
                className="h-10 w-full"
                value={form.endTime}
                onValueChange={(value) => update("endTime", value)}
                dateFormat="yyyy-MM-dd HH:mm"
              />
            </div>
          </div>
          {timeInvalid ? (
            <p className="text-xs text-destructive">结束时间不能早于开始时间</p>
          ) : null}
          <div className="flex items-center gap-2">
            <Checkbox
              id="schedule-all-day"
              checked={form.allDay}
              onCheckedChange={(checked) =>
                update("allDay", checked === true)
              }
            />
            <label htmlFor="schedule-all-day" className="text-sm font-medium">
              全天日程
            </label>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="schedule-location">
              地点
            </label>
            <Input
              id="schedule-location"
              placeholder="例如：3 楼会议室 A"
              value={form.location}
              onChange={(event) => update("location", event.target.value)}
            />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <label className="text-sm font-medium">优先级</label>
              <Select
                value={form.priority}
                onValueChange={(value) =>
                  update("priority", value as ScheduleFormState["priority"])
                }
              >
                <SelectTrigger>
                  <SelectValue placeholder="选择优先级" />
                </SelectTrigger>
                <SelectContent>
                  {SCHEDULE_PRIORITIES.map((priority) => (
                    <SelectItem key={priority} value={priority}>
                      {SCHEDULE_PRIORITY_LABELS[priority]}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium">状态</label>
              <Select
                value={form.status}
                onValueChange={(value) =>
                  update("status", value as ScheduleFormState["status"])
                }
              >
                <SelectTrigger>
                  <SelectValue placeholder="选择状态" />
                </SelectTrigger>
                <SelectContent>
                  {SCHEDULE_STATUSES.map((status) => (
                    <SelectItem key={status} value={status}>
                      {SCHEDULE_STATUS_LABELS[status]}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">标签</label>
            <TreeSelectMultiple
              data={tagTree ?? []}
              value={selectedTagIds}
              onValueChange={(value) =>
                update(
                  "tagIds",
                  value
                    .filter((id) => id.startsWith("tag:"))
                    .map((id) => id.slice("tag:".length)),
                )
              }
              placeholder={tagTree?.length ? "按分类选择标签…" : "暂无可用标签"}
              disabled={!tagTree?.length}
            />
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="schedule-description">
              描述
            </label>
            <Textarea
              id="schedule-description"
              placeholder="补充日程的说明或备注"
              value={form.description}
              onChange={(event) => update("description", event.target.value)}
            />
          </div>
        </div>
        <DialogFooter>
          <DialogFooterActions
            onCancel={() => onOpenChange(false)}
            onSave={onSave}
            saving={saving}
            canSubmit={canSubmit}
          />
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
