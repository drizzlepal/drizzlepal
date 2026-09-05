"use client";

import type { ReactNode } from "react";
import { CheckCircle2, Clock3, LoaderCircle, PauseCircle, XCircle } from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import type { TaskExecutionStatus, TaskLogLevel } from "@workspace/domains-taskcenter/domain";

const STATUS_LABELS: Record<TaskExecutionStatus, string> = {
  PENDING: "待执行", RUNNING: "执行中", SUCCESS: "成功", FAILED: "失败", CANCELED: "已取消", TIMEOUT: "超时",
};

const STATUS_CLASSES: Record<TaskExecutionStatus, string> = {
  PENDING: "ui-status-warning", RUNNING: "ui-status-running", SUCCESS: "ui-status-success",
  FAILED: "ui-status-danger", CANCELED: "text-muted-foreground", TIMEOUT: "ui-status-danger",
};

export function TaskCenterStatus({ status }: { status: TaskExecutionStatus }) {
  const Icon = status === "RUNNING" ? LoaderCircle : status === "SUCCESS" ? CheckCircle2 : status === "FAILED" || status === "TIMEOUT" ? XCircle : status === "CANCELED" ? PauseCircle : Clock3;
  return <span className={`inline-flex items-center gap-1.5 text-dp-xs font-medium ${STATUS_CLASSES[status]}`}><Icon className={`size-3.5 ${status === "RUNNING" ? "animate-spin" : ""}`} />{STATUS_LABELS[status]}</span>;
}

export function TaskCenterStatusLabel({ status }: { status: TaskExecutionStatus }) {
  return STATUS_LABELS[status];
}

export function TaskCenterLogLevel({ level }: { level: TaskLogLevel }) {
  const className = level === "ERROR" ? "ui-status-danger" : level === "WARN" ? "ui-status-warning" : level === "DEBUG" ? "text-muted-foreground" : "ui-status-running";
  return <span className={className}>{level}</span>;
}

export function TaskCenterEngineBadge({ children }: { children: ReactNode }) {
  return <Badge variant="outline" className="font-mono text-dp-xs">{children}</Badge>;
}
