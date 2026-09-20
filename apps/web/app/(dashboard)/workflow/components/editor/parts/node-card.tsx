"use client";

/**
 * 画布节点卡片渲染与编辑器工具桥：
 * - FlowNodeData：存储在节点 extInfo 上的业务数据形状
 * - nodeRegistries：flowgram 节点类型注册表
 * - DefinitionNodeCard：节点卡片渲染（图标/名称/类型）
 * - EditorTools：捕获 PlaygroundTools 并上报给父组件
 */
import * as React from "react";
import {
  useNodeRender,
  usePlaygroundTools,
  WorkflowNodeRenderer,
  type PlaygroundTools,
  type WorkflowNodeEntity,
  type WorkflowNodeRegistry,
} from "@flowgram.ai/free-layout-editor";
import { cn } from "@workspace/ui/lib/utils";
import type { WorkflowNodeConfig, WorkflowNodeType } from "@workspace/domains-workflow/domain";
import { NODE_TYPE_META, NODE_TYPES, resolveNodeType } from "./node-config-shared";
import { CycleHighlightContext } from "./cycle-context";

export type FlowNodeData = {
  name: string;
  type: WorkflowNodeType;
  config: WorkflowNodeConfig;
  inputMapping?: Record<string, string>;
  outputMapping?: Record<string, string>;
};

export const nodeRegistries: WorkflowNodeRegistry[] = NODE_TYPES.map((type) => ({
  type: type.toLowerCase(),
  meta: {
    defaultPorts: [{ type: "input" }, { type: "output" }],
  },
}));

export function DefinitionNodeCard({ node }: { node: WorkflowNodeEntity }) {
  const { selected, getExtInfo } = useNodeRender(node);
  const cycleNodes = React.useContext(CycleHighlightContext);
  const inCycle = cycleNodes.has(node.id);
  const data = (getExtInfo() ?? {}) as Partial<FlowNodeData>;
  const type = data.type ? resolveNodeType(data.type) : "STATIC_TASK";
  const meta = NODE_TYPE_META[type];
  const Icon = meta.icon;
  return (
    <WorkflowNodeRenderer
      node={node}
      className={cn(
        "rounded-[0.625rem] border bg-background px-3 py-2 shadow-sm",
        selected ? "outline outline-2 outline-offset-2 outline-primary" : "",
        inCycle ? "border-amber-500 ring-1 ring-amber-400/60" : "",
      )}
      style={{ minWidth: "10.5rem" }}
    >
      <div className="flex flex-col gap-1">
        <div className="flex items-center gap-1.5 text-xs font-medium">
          <Icon className={cn("size-3.5", meta.color)} />
          <span className="truncate">{meta.label}</span>
          {inCycle && (
            <span
              className="ml-auto rounded bg-amber-500/15 px-1 text-[10px] font-medium text-amber-600 dark:text-amber-400"
              title="该节点位于环中，需在回边上配置 loop_control"
            >
              ↻ 环
            </span>
          )}
        </div>
        <div className="truncate text-sm font-medium">{data.name || node.id}</div>
        <div className="truncate text-xs text-muted-foreground">{node.id}</div>
      </div>
    </WorkflowNodeRenderer>
  );
}

export function EditorTools({ onTools }: { onTools: (tools: PlaygroundTools) => void }) {
  const tools = usePlaygroundTools();
  React.useEffect(() => {
    onTools(tools);
    const timer = window.setTimeout(() => tools.fitView(), 0);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  return null;
}
