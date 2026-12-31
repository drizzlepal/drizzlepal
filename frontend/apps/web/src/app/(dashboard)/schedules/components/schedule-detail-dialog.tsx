"use client";

import { CalendarClock } from "lucide-react";
import { Tag } from "@workspace/business-ui/components/tag";
import { Button } from "@workspace/ui/components/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import type { Schedule } from "@workspace/domains-schedule/domain";
import { SchedulePriorityBadge as PriorityBadge, ScheduleStatusBadge as StatusBadge } from "@workspace/business-ui/components/schedule-badges";
import { formatDate, formatDateTime, parseScheduleDateTime } from "@workspace/commons/utils/date";

interface ScheduleDetailDialogProps {
  schedule: Schedule | null;
  onClose: () => void;
}

export function ScheduleDetailDialog({
  schedule,
  onClose,
}: ScheduleDetailDialogProps) {
  return (
    <Dialog open={Boolean(schedule)} onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="sm:max-w-xl">
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            <CalendarClock className="size-5 text-primary" />
            {schedule?.title}
          </DialogTitle>
          <DialogDescription>
            {schedule?.description || "暂无描述"}
          </DialogDescription>
        </DialogHeader>
        {schedule ? (
          <div className="grid gap-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <p className="text-xs font-medium text-muted-foreground">开始时间</p>
                <p className="text-sm">
                  {formatDateTime(parseScheduleDateTime(schedule.startTime))}
                </p>
              </div>
              <div className="space-y-1.5">
                <p className="text-xs font-medium text-muted-foreground">结束时间</p>
                <p className="text-sm">
                  {formatDateTime(parseScheduleDateTime(schedule.endTime))}
                </p>
              </div>
              <div className="space-y-1.5">
                <p className="text-xs font-medium text-muted-foreground">全天</p>
                <p className="text-sm">{schedule.allDay ? "是" : "否"}</p>
              </div>
              <div className="space-y-1.5">
                <p className="text-xs font-medium text-muted-foreground">地点</p>
                <p className="text-sm">{schedule.location || "-"}</p>
              </div>
              <div className="space-y-1.5">
                <p className="text-xs font-medium text-muted-foreground">优先级</p>
                <PriorityBadge priority={schedule.priority} />
              </div>
              <div className="space-y-1.5">
                <p className="text-xs font-medium text-muted-foreground">状态</p>
                <StatusBadge status={schedule.status} />
              </div>
            </div>
            <div className="space-y-1.5">
              <p className="text-xs font-medium text-muted-foreground">标签</p>
              {schedule.tags && schedule.tags.length > 0 ? (
                <div className="flex flex-wrap gap-1">
                  {schedule.tags.map((tag) => (
                    <Tag key={tag.id} name={tag.name} color={tag.color} />
                  ))}
                </div>
              ) : (
                <p className="text-sm text-muted-foreground">-</p>
              )}
            </div>
            <div className="space-y-1.5">
              <p className="text-xs font-medium text-muted-foreground">创建人</p>
              <p className="font-mono text-sm">{schedule.ownerId}</p>
            </div>
            {schedule.allDay ? (
              <p className="text-xs text-muted-foreground">
                日期：
                {formatDate(parseScheduleDateTime(schedule.startTime))}
                （全天）
              </p>
            ) : null}
          </div>
        ) : null}
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>
            关闭
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
