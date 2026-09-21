"use client";

import * as React from "react";
import { GitBranch, LayoutGrid, Variable, X } from "lucide-react";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { ZoomIn, ZoomOut } from "lucide-react";
import type { PlaygroundTools } from "@flowgram.ai/free-layout-editor";
import type { WorkflowGraph, WorkflowNodeType } from "@workspace/domains-workflow/domain";
import { NODE_TYPE_META, NODE_TYPES } from "./node-config-shared";
import { analyzeRisk, VERDICT_META } from "./risk-report";

interface ToolbarProps {
  graph: WorkflowGraph;
  newNodeLabel: string;
  setNewNodeLabel: (label: string) => void;
  showEdgePanel: boolean;
  setShowEdgePanel: (show: boolean) => void;
  showVariablePanel: boolean;
  setShowVariablePanel: (show: boolean) => void;
  onAddNode: (type: WorkflowNodeType) => void;
  onRelayout: () => void;
  onRemoveSelected: () => void;
  selectedId: string | null;
  tools: PlaygroundTools | null;
}

export function Toolbar({
  graph,
  newNodeLabel,
  setNewNodeLabel,
  showEdgePanel,
  setShowEdgePanel,
  showVariablePanel,
  setShowVariablePanel,
  onAddNode,
  onRelayout,
  onRemoveSelected,
  selectedId,
  tools,
}: ToolbarProps) {
  const risk = React.useMemo(() => analyzeRisk(graph), [graph]);
  return (
    <div className="flex flex-wrap items-center gap-2 border-b p-3">
      <span className="mr-1 text-sm text-muted-foreground">添加节点：</span>
      {NODE_TYPES.map((type) => {
        const meta = NODE_TYPE_META[type as WorkflowNodeType];
        if (!meta) return null;
        const Icon = meta.icon;
        return (
          <Button key={type} type="button" size="sm" variant="outline" onClick={() => onAddNode(type as WorkflowNodeType)}>
            <Icon className="size-4" />
            {meta.label}
          </Button>
        );
      })}
      <Input
        type="text"
        value={newNodeLabel}
        placeholder="新节点名称（可选）"
        onChange={(e) => setNewNodeLabel(e.target.value)}
        className="ml-2 max-w-xs"
      />
      <div className="ml-auto flex items-center gap-2">
        <ToolbarZoom tools={tools} />
        <Button
          type="button"
          size="sm"
          variant={showEdgePanel ? "secondary" : "ghost"}
          onClick={() => setShowEdgePanel(!showEdgePanel)}
        >
          <GitBranch className="size-4" />
          连线 ({graph.edges.length})
        </Button>
        <Button
          type="button"
          size="sm"
          variant={showVariablePanel ? "secondary" : "ghost"}
          onClick={() => setShowVariablePanel(!showVariablePanel)}
        >
          <Variable className="size-4" />
          变量
        </Button>
        <Button
          type="button"
          size="sm"
          variant="ghost"
          onClick={onRelayout}
          disabled={graph.nodes.length === 0}
        >
          <LayoutGrid className="size-4" />
          重新布局
        </Button>
        <span className="text-xs text-muted-foreground">
          节点 {graph.nodes.length}
        </span>
        {risk.verdict && (
          <span
            className={cn("text-xs font-medium", VERDICT_META[risk.verdict].className)}
            title={
              risk.uncontrolledBackEdges > 0
                ? `${risk.uncontrolledBackEdges} 条回边缺少 loop_control`
                : risk.worstCaseWallClockSeconds != null
                  ? `环最坏耗时约 ${risk.worstCaseWallClockSeconds}s`
                  : undefined
            }
          >
            ↻ {risk.loopCount} 环 · {VERDICT_META[risk.verdict].label}
          </span>
        )}
        {selectedId && (
          <Button type="button" size="sm" variant="ghost" onClick={onRemoveSelected}>
            <X className="size-4" />
            删除节点
          </Button>
        )}
      </div>
    </div>
  );
}
export function ToolbarZoom({ tools }: { tools: PlaygroundTools | null }) {
  if (!tools) return null;
  return (
    <div className="mr-1 flex items-center gap-1">
      <Button
        type="button"
        size="icon"
        variant="ghost"
        className="size-7"
        title="放大"
        onClick={() => tools.zoomin()}
      >
        <ZoomIn className="size-4" />
      </Button>
      <Button
        type="button"
        size="icon"
        variant="ghost"
        className="size-7"
        title="缩小"
        onClick={() => tools.zoomout()}
      >
        <ZoomOut className="size-4" />
      </Button>
    </div>
  );
}
