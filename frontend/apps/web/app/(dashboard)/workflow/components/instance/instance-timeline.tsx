"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { NodeTypeIcon, EVENT_TYPE_ICONS } from "../shared/workflow-icons";
import { StatusBadge } from "../shared/status-badge";
import type { WorkflowEvent, WorkflowNodeType, WorkflowNodeStatus } from "../../lib/workflow-types";

// ==================== 时间线组件 ====================

interface InstanceTimelineProps {
  events: WorkflowEvent[];
  className?: string;
}

export function InstanceTimeline({ events, className }: InstanceTimelineProps) {
  if (!events || events.length === 0) {
    return (
      <div className="py-8 text-center text-sm text-muted-foreground">
        暂无事件记录
      </div>
    );
  }

  // 按时间倒序排列
  const sortedEvents = [...events].sort(
    (a, b) => new Date(b.timestamp).getTime() - new Date(a.timestamp).getTime()
  );

  return (
    <div className={cn("relative space-y-4", className)}>
      {/* 时间线轴 */}
      <div className="absolute left-4 top-0 bottom-0 w-px bg-border" />

      {sortedEvents.map((event, index) => (
        <TimelineEvent key={`${event.timestamp}-${index}`} event={event} />
      ))}
    </div>
  );
}

// ==================== 单个事件 ====================

interface TimelineEventProps {
  event: WorkflowEvent;
}

function TimelineEvent({ event }: TimelineEventProps) {
  const Icon = EVENT_TYPE_ICONS[event.type];
  const time = formatTime(event.timestamp);

  return (
    <div className="relative flex gap-4 pl-4">
      {/* 时间线节点 */}
      <div className="absolute left-2.5 top-1 z-10 flex size-3 items-center justify-center rounded-full border bg-background">
        {Icon && <Icon className="size-2 text-muted-foreground" />}
      </div>

      {/* 事件内容 */}
      <div className="flex-1 space-y-1 rounded-lg border p-3">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <span className="text-sm font-medium">{formatEventType(event.type)}</span>
            {event.nodeKey && (
              <span className="font-mono text-xs text-muted-foreground">
                [{event.nodeKey}]
              </span>
            )}
          </div>
          <span className="text-xs text-muted-foreground">{time}</span>
        </div>

        {event.detail && Object.keys(event.detail).length > 0 && (
          <pre className="mt-2 max-h-32 overflow-auto rounded bg-muted/50 p-2 text-xs">
            {JSON.stringify(event.detail, null, 2)}
          </pre>
        )}
      </div>
    </div>
  );
}

// ==================== 工具函数 ====================

function formatEventType(type: string): string {
  const labels: Record<string, string> = {
    NODE_STARTED: "节点开始",
    NODE_COMPLETED: "节点完成",
    NODE_FAILED: "节点失败",
    NODE_BLOCKED: "节点阻塞",
    INSTANCE_STARTED: "实例启动",
    INSTANCE_COMPLETED: "实例完成",
    INSTANCE_FAILED: "实例失败",
    INSTANCE_CANCELLED: "实例取消",
    INSTANCE_RESUMED: "实例恢复",
  };
  return labels[type] ?? type;
}

function formatTime(timestamp: string): string {
  try {
    const date = new Date(timestamp);
    return date.toLocaleString("zh-CN", {
      month: "2-digit",
      day: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
      second: "2-digit",
    });
  } catch {
    return timestamp;
  }
}
