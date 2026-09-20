"use client";

/**
 * 节点类型的共享元数据与配置工厂：图标/标签/配色、新节点默认配置、
 * 命名与类型解析。被编辑器主组件、节点卡片与配置面板共用。
 */
import * as React from "react";
import {
  Brain,
  Clock,
  Cpu,
  GitBranch,
  GitMerge,
  RotateCcw,
  UserCheck,
  Webhook,
} from "lucide-react";
import type {
  WorkflowNodeConfig,
  WorkflowNodeType,
} from "@workspace/domains-workflow/domain";

export const NODE_TYPE_META: Record<
  WorkflowNodeType,
  { label: string; icon: React.ComponentType<{ className?: string }>; color: string }
> = {
  STATIC_TASK: { label: "静态任务", icon: Cpu, color: "text-slate-500" },
  BOUNDED_FOREACH: { label: "有界批处理", icon: RotateCcw, color: "text-indigo-500" },
  BOUNDED_RETRY_LOOP: { label: "有界重试", icon: GitMerge, color: "text-orange-500" },
  CONDITIONAL_BRANCH: { label: "条件分支", icon: GitBranch, color: "text-cyan-500" },
  AGENT_ISLAND: { label: "智能体孤岛", icon: Brain, color: "text-violet-500" },
  MANUAL: { label: "人工节点", icon: UserCheck, color: "text-amber-500" },
  DELAY: { label: "等待节点", icon: Clock, color: "text-sky-500" },
  HTTP: { label: "HTTP节点", icon: Webhook, color: "text-emerald-500" },
};

export const NODE_TYPES = Object.keys(NODE_TYPE_META) as WorkflowNodeType[];

export function emptyConfig(type: WorkflowNodeType): WorkflowNodeConfig {
  switch (type) {
    case "STATIC_TASK":
      return { executor: "http", command: "", timeoutSeconds: 60, retry: 0 };
    case "BOUNDED_FOREACH":
      return { foreachItems: [], foreachTemplateNode: "", foreachMaxParallel: 8, foreachHardCap: 1000, foreachOnItemFailure: "fail_fast" };
    case "BOUNDED_RETRY_LOOP":
      return { retryBody: "", retryCondition: "", retryMaxIterations: 3, retryBackoff: "exponential", retryBaseDelaySeconds: 10 };
    case "CONDITIONAL_BRANCH":
      return { branchCondition: "" };
    case "AGENT_ISLAND":
      return {
        islandGoal: "",
        islandRuntime: "pi",
        islandInputSchema: {},
        islandOutputSchema: {},
        islandAllowedTools: [],
        islandDeniedTools: [],
        islandMaxIterations: 30,
        islandTimeoutSeconds: 900,
        islandMaxCostUsd: 5,
        islandMaxSubagentDepth: 2,
        islandIdempotencyKey: "",
        islandOnConstraintViolation: "fail",
        islandFallbackNode: "",
        islandSystemPrompt: "",
      };
    case "MANUAL":
      return { manualTitle: "", manualAssignees: [] };
    case "DELAY":
      return { delaySeconds: 1 };
    case "HTTP":
      return { httpMethod: "GET", httpUrl: "", httpHeaders: {}, httpBody: "", httpTimeout: 60 };
  }
}

export function selectNextLabel(type: WorkflowNodeType, index: number) {
  const labels: Record<WorkflowNodeType, string> = {
    STATIC_TASK: "静态任务",
    BOUNDED_FOREACH: "有界批处理",
    BOUNDED_RETRY_LOOP: "有界重试",
    CONDITIONAL_BRANCH: "条件分支",
    AGENT_ISLAND: "智能体孤岛",
    MANUAL: "人工确认",
    DELAY: "固定等待",
    HTTP: "调用接口",
  };
  return `${labels[type]} ${index}`;
}

export function resolveNodeType(raw: unknown): WorkflowNodeType {
  const s = String(raw ?? "").toUpperCase();
  return NODE_TYPE_META[s as WorkflowNodeType] ? (s as WorkflowNodeType) : "STATIC_TASK";
}
