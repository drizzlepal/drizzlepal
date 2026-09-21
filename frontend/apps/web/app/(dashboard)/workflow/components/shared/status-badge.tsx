"use client";

import { Badge } from "@workspace/ui/components/badge";
import { cn } from "@workspace/ui/lib/utils";
import type {
  WorkflowDefinitionStatus,
  WorkflowInstanceStatus,
  WorkflowNodeStatus,
} from "../../lib/workflow-types";

// ==================== 状态颜色映射 ====================

const INSTANCE_STATUS_COLORS: Record<WorkflowInstanceStatus, string> = {
  RUNNING: "border-sky-500/40 bg-sky-500/10 text-sky-400",
  BLOCKED: "border-amber-500/40 bg-amber-500/10 text-amber-500",
  SUCCEEDED: "border-emerald-500/40 bg-emerald-500/10 text-emerald-400",
  FAILED: "border-destructive/40 bg-destructive/10 text-destructive",
  CANCELLED: "bg-muted text-muted-foreground",
};

const NODE_STATUS_COLORS: Record<WorkflowNodeStatus, string> = {
  PENDING: "bg-muted text-muted-foreground",
  RUNNING: "border-sky-500/40 bg-sky-500/10 text-sky-400",
  BLOCKED: "border-amber-500/40 bg-amber-500/10 text-amber-500",
  SUCCEEDED: "border-emerald-500/40 bg-emerald-500/10 text-emerald-400",
  FAILED: "border-destructive/40 bg-destructive/10 text-destructive",
  CANCELLED: "bg-muted text-muted-foreground",
};

const DEFINITION_STATUS_COLORS: Record<WorkflowDefinitionStatus, string> = {
  DRAFT: "bg-muted text-muted-foreground",
  ENABLED: "border-emerald-500/40 bg-emerald-500/10 text-emerald-400",
  DISABLED: "bg-muted text-muted-foreground",
};

const STATUS_LABELS: Record<string, string> = {
  // 实例状态
  RUNNING: "运行中",
  BLOCKED: "阻塞",
  SUCCEEDED: "成功",
  FAILED: "失败",
  CANCELLED: "已取消",
  // 节点状态
  PENDING: "待执行",
  // 定义状态
  DRAFT: "草稿",
  ENABLED: "已发布",
  DISABLED: "已停用",
};

// ==================== 组件 ====================

interface StatusBadgeProps {
  status: WorkflowInstanceStatus | WorkflowNodeStatus | WorkflowDefinitionStatus;
  variant?: "default" | "outline";
  className?: string;
}

export function StatusBadge({ status, variant = "outline", className }: StatusBadgeProps) {
  const colors =
    INSTANCE_STATUS_COLORS[status as WorkflowInstanceStatus] ??
    NODE_STATUS_COLORS[status as WorkflowNodeStatus] ??
    DEFINITION_STATUS_COLORS[status as WorkflowDefinitionStatus] ??
    "bg-muted text-muted-foreground";

  const label = STATUS_LABELS[status] ?? status;

  return (
    <Badge variant={variant} className={cn(colors, className)}>
      {label}
    </Badge>
  );
}

// ==================== 工具函数 ====================

export function getStatusColor(status: WorkflowInstanceStatus | WorkflowNodeStatus): string {
  return (
    INSTANCE_STATUS_COLORS[status as WorkflowInstanceStatus] ??
    NODE_STATUS_COLORS[status as WorkflowNodeStatus] ??
    "bg-muted text-muted-foreground"
  );
}

export function getStatusLabel(status: string): string {
  return STATUS_LABELS[status] ?? status;
}
