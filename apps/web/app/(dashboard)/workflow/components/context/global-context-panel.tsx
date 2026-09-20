"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { Badge } from "@workspace/ui/components/badge";
import { ChevronDown, ChevronRight, Globe, Clock, User } from "lucide-react";
import { StatusBadge } from "../shared/status-badge";
import type { WorkflowInstance, WorkflowInstanceStatus } from "../../lib/workflow-types";

// ==================== Props ====================

interface GlobalContextPanelProps {
  instance: WorkflowInstance;
  className?: string;
}

// ==================== 主组件 ====================

export function GlobalContextPanel({ instance, className }: GlobalContextPanelProps) {
  const [expandedSections, setExpandedSections] = React.useState<Set<string>>(
    new Set(["basic", "input", "variables"])
  );

  const toggleSection = (section: string) => {
    setExpandedSections((prev) => {
      const next = new Set(prev);
      if (next.has(section)) {
        next.delete(section);
      } else {
        next.add(section);
      }
      return next;
    });
  };

  return (
    <div className={cn("space-y-3", className)}>
      {/* 基本信息 */}
      <ContextSection
        title="基本信息"
        icon={<Globe className="size-4" />}
        expanded={expandedSections.has("basic")}
        onToggle={() => toggleSection("basic")}
      >
        <div className="space-y-2">
          <InfoRow label="实例ID" value={instance.id} mono />
          <InfoRow label="流程编码" value={instance.code} mono />
          <InfoRow label="流程名称" value={instance.name} />
          <InfoRow label="状态" value={<StatusBadge status={instance.status} />} />
          {instance.triggerSource && (
            <InfoRow label="触发方式" value={instance.triggerSource} />
          )}
          {instance.operatorId && (
            <InfoRow label="操作人" value={instance.operatorId} icon={<User className="size-3" />} />
          )}
          {instance.startedAt && (
            <InfoRow label="开始时间" value={formatTime(instance.startedAt)} icon={<Clock className="size-3" />} />
          )}
          {instance.finishedAt && (
            <InfoRow label="结束时间" value={formatTime(instance.finishedAt)} icon={<Clock className="size-3" />} />
          )}
        </div>
      </ContextSection>

      {/* 输入参数 */}
      <ContextSection
        title="输入参数"
        icon={<span className="font-mono text-xs">IN</span>}
        expanded={expandedSections.has("input")}
        onToggle={() => toggleSection("input")}
        badge={instance.input ? Object.keys(instance.input).length : 0}
      >
        {instance.input && Object.keys(instance.input).length > 0 ? (
          <pre className="max-h-48 overflow-auto rounded-lg bg-muted/50 p-3 text-xs">
            {JSON.stringify(instance.input, null, 2)}
          </pre>
        ) : (
          <p className="text-sm text-muted-foreground">无输入参数</p>
        )}
      </ContextSection>

      {/* 流程变量 */}
      <ContextSection
        title="流程变量"
        icon={<span className="font-mono text-xs">VAR</span>}
        expanded={expandedSections.has("variables")}
        onToggle={() => toggleSection("variables")}
        badge={instance.variables ? Object.keys(instance.variables).length : 0}
      >
        {instance.variables && Object.keys(instance.variables).length > 0 ? (
          <pre className="max-h-48 overflow-auto rounded-lg bg-muted/50 p-3 text-xs">
            {JSON.stringify(instance.variables, null, 2)}
          </pre>
        ) : (
          <p className="text-sm text-muted-foreground">无流程变量</p>
        )}
      </ContextSection>

      {/* 事件历史 */}
      <ContextSection
        title="事件历史"
        icon={<span className="font-mono text-xs">EVT</span>}
        expanded={expandedSections.has("events")}
        onToggle={() => toggleSection("events")}
        badge={instance.events?.length ?? 0}
      >
        {instance.events && instance.events.length > 0 ? (
          <div className="max-h-48 space-y-2 overflow-auto">
            {instance.events.map((event, index) => (
              <div key={index} className="flex items-start gap-2 text-xs">
                <Badge variant="outline" className="shrink-0">
                  {event.type}
                </Badge>
                <span className="text-muted-foreground">
                  {event.nodeKey && <span className="font-mono">[{event.nodeKey}]</span>}
                  {' '}{formatTime(event.timestamp)}
                </span>
              </div>
            ))}
          </div>
        ) : (
          <p className="text-sm text-muted-foreground">无事件记录</p>
        )}
      </ContextSection>
    </div>
  );
}

// ==================== 辅助组件 ====================

interface ContextSectionProps {
  title: string;
  icon: React.ReactNode;
  expanded: boolean;
  onToggle: () => void;
  badge?: number;
  children: React.ReactNode;
}

function ContextSection({ title, icon, expanded, onToggle, badge, children }: ContextSectionProps) {
  return (
    <div className="rounded-lg border">
      <button
        type="button"
        className="flex w-full items-center gap-2 p-3 text-left hover:bg-muted/50"
        onClick={onToggle}
      >
        {expanded ? (
          <ChevronDown className="size-4 text-muted-foreground" />
        ) : (
          <ChevronRight className="size-4 text-muted-foreground" />
        )}
        {icon}
        <span className="text-sm font-medium">{title}</span>
        {badge !== undefined && badge > 0 && (
          <Badge variant="secondary" className="ml-auto text-xs">
            {badge}
          </Badge>
        )}
      </button>
      {expanded && <div className="border-t p-3">{children}</div>}
    </div>
  );
}

interface InfoRowProps {
  label: string;
  value?: string | React.ReactNode;
  icon?: React.ReactNode;
  mono?: boolean;
}

function InfoRow({ label, value, icon, mono }: InfoRowProps) {
  return (
    <div className="flex items-center justify-between text-sm">
      <span className="text-muted-foreground">{label}</span>
      <span className={cn("flex items-center gap-1", mono && "font-mono text-xs")}>
        {icon}
        {typeof value === "string" ? value : value ?? "-"}
      </span>
    </div>
  );
}

// ==================== 工具函数 ====================

function formatTime(timestamp: string | null | undefined): string {
  if (!timestamp) return "-";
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
