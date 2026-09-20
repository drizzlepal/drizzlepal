"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { X, Variable, Database, Cpu, Settings } from "lucide-react";
import type { WorkflowGraph, WorkflowNodeSpec, WorkflowNodeType } from "../../lib/workflow-types";

// ==================== Props ====================

interface VariablePreviewPanelProps {
  graph: WorkflowGraph;
  onClose: () => void;
}

// ==================== 变量类型定义 ====================

interface VariableInfo {
  name: string;
  source: string;
  type: "input" | "variable" | "node-output";
  nodeKey?: string;
  description?: string;
}

// ==================== 主组件 ====================

export function VariablePreviewPanel({ graph, onClose }: VariablePreviewPanelProps) {
  // 收集所有变量
  const variables = React.useMemo(() => {
    const vars: VariableInfo[] = [];

    // 1. 输入变量（从 inputMapping 收集）
    const inputVars = new Set<string>();
    graph.nodes.forEach((node) => {
      if (node.inputMapping) {
        Object.values(node.inputMapping).forEach((expr) => {
          if (typeof expr === "string") {
            const match = expr.match(/#\{input\.([^}]+)\}/);
            if (match && match[1]) inputVars.add(match[1]);
          }
        });
      }
    });
    inputVars.forEach((name) => {
      vars.push({
        name: `input.${name}`,
        source: "输入参数",
        type: "input",
        description: "流程启动时传入的参数",
      });
    });

    // 如果没有明确的输入变量，添加提示
    if (inputVars.size === 0) {
      vars.push({
        name: "input.*",
        source: "输入参数",
        type: "input",
        description: "流程启动时传入的参数（未定义具体字段）",
      });
    }

    // 2. 节点输出变量
    graph.nodes.forEach((node) => {
      const outputKey = `steps.${node.key}.output`;
      vars.push({
        name: outputKey,
        source: `${node.name} (${node.key})`,
        type: "node-output",
        nodeKey: node.key,
        description: `节点 ${node.name} 的输出结果`,
      });
    });

    // 3. 流程变量（从 outputMapping 收集）
    const flowVars = new Set<string>();
    graph.nodes.forEach((node) => {
      if (node.outputMapping) {
        Object.keys(node.outputMapping).forEach((key) => {
          if (key.startsWith("variables.")) {
            flowVars.add(key.replace("variables.", ""));
          }
        });
      }
    });
    flowVars.forEach((name) => {
      vars.push({
        name: `variables.${name}`,
        source: "流程变量",
        type: "variable",
        description: "跨节点共享的流程变量",
      });
    });

    return vars;
  }, [graph]);

  // 按类型分组
  const grouped = React.useMemo(() => {
    const groups: Record<string, VariableInfo[]> = {
      input: [],
      "node-output": [],
      variable: [],
    };
    variables.forEach((v) => {
      groups[v.type]?.push(v);
    });
    return groups;
  }, [variables]);

  return (
    <div className="absolute top-3 right-3 z-10 w-80 rounded-xl border bg-background shadow-lg">
      {/* 头部 */}
      <div className="flex items-center justify-between border-b p-3">
        <div className="flex items-center gap-2">
          <Variable className="size-4 text-muted-foreground" />
          <span className="text-sm font-medium">变量预览</span>
        </div>
        <Button type="button" size="icon" variant="ghost" className="size-6" onClick={onClose}>
          <X className="size-4" />
        </Button>
      </div>

      {/* 变量列表 */}
      <div className="max-h-96 overflow-auto p-3">
        {variables.length === 0 ? (
          <div className="py-4 text-center text-sm text-muted-foreground">
            暂无变量定义
          </div>
        ) : (
          <div className="space-y-4">
            {/* 输入参数 */}
            {grouped.input && grouped.input.length > 0 && (
              <VariableGroup
                title="输入参数"
                icon={<Database className="size-4" />}
                variables={grouped.input}
                color="text-blue-500"
              />
            )}

            {/* 节点输出 */}
            {grouped["node-output"] && grouped["node-output"].length > 0 && (
              <VariableGroup
                title="节点输出"
                icon={<Cpu className="size-4" />}
                variables={grouped["node-output"]}
                color="text-violet-500"
              />
            )}

            {/* 流程变量 */}
            {grouped.variable && grouped.variable.length > 0 && (
              <VariableGroup
                title="流程变量"
                icon={<Settings className="size-4" />}
                variables={grouped.variable}
                color="text-emerald-500"
              />
            )}
          </div>
        )}
      </div>

      {/* 底部提示 */}
      <div className="border-t p-3">
        <p className="text-xs text-muted-foreground">
          使用 <code className="font-mono">#{'{'}variable{'}'}</code> 语法在配置中引用变量
        </p>
      </div>
    </div>
  );
}

// ==================== 变量分组组件 ====================

interface VariableGroupProps {
  title: string;
  icon: React.ReactNode;
  variables: VariableInfo[];
  color: string;
}

function VariableGroup({ title, icon, variables, color }: VariableGroupProps) {
  return (
    <div>
      <div className={cn("mb-2 flex items-center gap-1.5 text-xs font-medium", color)}>
        {icon}
        {title}
      </div>
      <div className="space-y-1">
        {variables.map((v) => (
          <div
            key={v.name}
            className="flex items-start gap-2 rounded bg-muted/50 px-2 py-1.5"
          >
            <code className="flex-1 font-mono text-xs">{v.name}</code>
          </div>
        ))}
      </div>
    </div>
  );
}
