"use client";

import { Cpu, RotateCcw, GitMerge, GitBranch, Brain, Clock, UserCheck, Webhook, FileText, Play, Pause, X } from "lucide-react";
import { cn } from "@workspace/ui/lib/utils";
import type { WorkflowNodeType, WorkflowInstanceStatus, WorkflowNodeStatus } from "../../lib/workflow-types";


export const NODE_TYPE_ICONS: Record<WorkflowNodeType, React.ComponentType<{ className?: string }>> = {
  STATIC_TASK: Cpu,
  BOUNDED_FOREACH: RotateCcw,
  BOUNDED_RETRY_LOOP: GitMerge,
  CONDITIONAL_BRANCH: GitBranch,
  AGENT_ISLAND: Brain,
  MANUAL: UserCheck,
  DELAY: Clock,
  HTTP: Webhook,
};

export const NODE_TYPE_COLORS: Record<WorkflowNodeType, string> = {
  STATIC_TASK: "text-slate-500",
  BOUNDED_FOREACH: "text-indigo-500",
  BOUNDED_RETRY_LOOP: "text-orange-500",
  CONDITIONAL_BRANCH: "text-cyan-500",
  AGENT_ISLAND: "text-violet-500",
  MANUAL: "text-amber-500",
  DELAY: "text-sky-500",
  HTTP: "text-emerald-500",
};

export const NODE_TYPE_LABELS: Record<WorkflowNodeType, string> = {
  STATIC_TASK: "静态任务",
  BOUNDED_FOREACH: "有界批处理",
  BOUNDED_RETRY_LOOP: "有界重试",
  CONDITIONAL_BRANCH: "条件分支",
  AGENT_ISLAND: "智能体孤岛",
  MANUAL: "人工审批",
  DELAY: "等待",
  HTTP: "HTTP请求",
};

// ==================== 实例状态图标 ====================

export const INSTANCE_STATUS_ICONS: Record<WorkflowInstanceStatus, React.ComponentType<{ className?: string }>> = {
  RUNNING: Play,
  BLOCKED: Pause,
  SUCCEEDED: FileText,
  FAILED: X,
  CANCELLED: X,
};

// ==================== 节点状态图标 ====================

export const NODE_STATUS_ICONS: Record<WorkflowNodeStatus, React.ComponentType<{ className?: string }>> = {
  PENDING: Clock,
  RUNNING: Play,
  BLOCKED: Pause,
  SUCCEEDED: FileText,
  FAILED: X,
  CANCELLED: X,
};

// ==================== 事件类型图标 ====================

export const EVENT_TYPE_ICONS: Record<string, React.ComponentType<{ className?: string }>> = {
  NODE_STARTED: Play,
  NODE_COMPLETED: FileText,
  NODE_FAILED: X,
  NODE_BLOCKED: Pause,
  INSTANCE_STARTED: Play,
  INSTANCE_COMPLETED: FileText,
  INSTANCE_FAILED: X,
  INSTANCE_CANCELLED: X,
  INSTANCE_RESUMED: RotateCcw,
};

// ==================== 便捷组件 ====================

interface NodeTypeIconProps {
  type: WorkflowNodeType;
  className?: string;
  showLabel?: boolean;
}

export function NodeTypeIcon({ type, className, showLabel }: NodeTypeIconProps) {
  const Icon = NODE_TYPE_ICONS[type];
  const color = NODE_TYPE_COLORS[type];
  const label = NODE_TYPE_LABELS[type];

  return (
    <span className="inline-flex items-center gap-1.5">
      <Icon className={cn("size-4", color, className)} />
      {showLabel && <span className="text-xs">{label}</span>}
    </span>
  );
}

interface StatusIconProps {
  status: WorkflowInstanceStatus | WorkflowNodeStatus;
  className?: string;
}

export function StatusIcon({ status, className }: StatusIconProps) {
  const Icon =
    INSTANCE_STATUS_ICONS[status as WorkflowInstanceStatus] ??
    NODE_STATUS_ICONS[status as WorkflowNodeStatus];
  return Icon ? <Icon className={cn("size-4", className)} /> : null;
}
