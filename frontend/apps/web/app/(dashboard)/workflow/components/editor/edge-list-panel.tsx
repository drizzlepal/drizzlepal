"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Textarea } from "@workspace/ui/components/textarea";
import { X, GitBranch, ChevronDown, ChevronRight, Pencil, Trash2, RefreshCw, Timer, AlertTriangle } from "lucide-react";
import type { WorkflowEdgeSpec, WorkflowNodeSpec, LoopControl } from "../../lib/workflow-types";

// ==================== Props ====================

interface EdgeListPanelProps {
  edges: WorkflowEdgeSpec[];
  nodes: WorkflowNodeSpec[];
  onEdgeUpdate: (index: number, condition: string) => void;
  onEdgeDelete: (index: number) => void;
  onLoopControlUpdate?: (index: number, loopControl: LoopControl) => void;
}

// ==================== 主组件 ====================

export function EdgeListPanel({
  edges,
  nodes,
  onEdgeUpdate,
  onEdgeDelete,
  onLoopControlUpdate,
}: EdgeListPanelProps) {
  const [expandedIndex, setExpandedIndex] = React.useState<number | null>(null);
  const [editingCondition, setEditingCondition] = React.useState<string>("");
  const [editingLoopControl, setEditingLoopControl] = React.useState<LoopControl>({});

  // 节点名称映射
  const nodeNames = React.useMemo(() => {
    const map = new Map<string, string>();
    nodes.forEach((n) => map.set(n.key, n.name));
    return map;
  }, [nodes]);

  const handleExpand = React.useCallback((index: number) => {
    setExpandedIndex((prev) => (prev === index ? null : index));
    setEditingCondition(edges[index]?.condition ?? "");
  }, [edges]);

  const handleSave = React.useCallback(() => {
    if (expandedIndex !== null) {
      onEdgeUpdate(expandedIndex, editingCondition.trim());
      if (onLoopControlUpdate && edges[expandedIndex]?.loopControl) {
        onLoopControlUpdate(expandedIndex, editingLoopControl);
      }
      setExpandedIndex(null);
    }
  }, [expandedIndex, editingCondition, editingLoopControl, onEdgeUpdate, onLoopControlUpdate]);

  if (edges.length === 0) {
    return (
      <div className="rounded-lg border border-dashed p-4 text-center text-sm text-muted-foreground">
        <GitBranch className="mx-auto mb-2 size-8 opacity-50" />
        <p>暂无连线</p>
        <p className="text-xs">在画布上连接节点来创建连线</p>
      </div>
    );
  }

  return (
    <div className="space-y-2">
      {edges.map((edge, index) => {
        const sourceName = nodeNames.get(edge.from) ?? edge.from;
        const targetName = nodeNames.get(edge.to) ?? edge.to;
        const isExpanded = expandedIndex === index;
        const hasCondition = Boolean(edge.condition);

        return (
          <div
            key={`${edge.from}-${edge.to}`}
            className={cn(
              "rounded-lg border transition-colors",
              isExpanded && "border-primary/50 bg-muted/30"
            )}
          >
            {/* 边头部 */}
            <div
              className="flex cursor-pointer items-center gap-2 p-3"
              onClick={() => handleExpand(index)}
            >
              {isExpanded ? (
                <ChevronDown className="size-4 text-muted-foreground" />
              ) : (
                <ChevronRight className="size-4 text-muted-foreground" />
              )}
              <GitBranch className="size-4 text-muted-foreground" />
              <span className="flex-1 text-sm">
                <span className="font-medium">{sourceName}</span>
                <span className="mx-2 text-muted-foreground">→</span>
                <span className="font-medium">{targetName}</span>
              </span>
              {hasCondition && (
                <span className="rounded bg-primary/10 px-1.5 py-0.5 text-xs text-primary">
                  有条件
                </span>
              )}
              <Button
                type="button"
                size="icon"
                variant="ghost"
                className="size-6"
                onClick={(e) => {
                  e.stopPropagation();
                  handleExpand(index);
                }}
              >
                <Pencil className="size-3" />
              </Button>
              <Button
                type="button"
                size="icon"
                variant="ghost"
                className="size-6 text-destructive"
                onClick={(e) => {
                  e.stopPropagation();
                  onEdgeDelete(index);
                }}
              >
                <Trash2 className="size-3" />
              </Button>
            </div>

            {/* 展开的条件编辑区 */}
            {isExpanded && (
              <div className="border-t px-3 pb-3 pt-2 space-y-3">
                <label className="mb-1 block text-xs font-medium text-muted-foreground">
                  条件表达式 (SpEL)
                </label>
                <Textarea
                  value={editingCondition}
                  placeholder="留空表示无条件通过"
                  rows={2}
                  onChange={(e) => setEditingCondition(e.target.value)}
                  className="mb-2"
                />
                <p className="mb-2 text-xs text-muted-foreground">
                  可用变量：<code className="font-mono">input.xxx</code>、
                  <code className="font-mono">variables.xxx</code>、
                  <code className="font-mono">steps.xxx.output.yyy</code>
                </p>

                {/* Loop Control 配置（回边专用） */}
                {edge.loopControl && (
                  <div className="border-t pt-3">
                    <div className="flex items-center gap-2 mb-2">
                      <RefreshCw className="size-4 text-amber-500" />
                      <AlertTriangle className="size-4 text-amber-500" />
                      <span className="font-medium text-amber-700 dark:text-amber-300">
                        回边 Loop Control（闭合环的工程终止保证）
                      </span>
                    </div>
                    <div className="grid grid-cols-2 gap-2 mb-2">
                      <div>
                        <label className="mb-1 block text-xs font-medium">Max Iterations</label>
                        <Input
                          type="number"
                          min={1}
                          max={10000}
                          value={edge.loopControl.maxIterations ?? ""}
                          placeholder="如 40"
                          onChange={(e) => setEditingLoopControl(
                            (prev) => ({ ...prev, maxIterations: e.target.value ? parseInt(e.target.value) : undefined })
                          )}
                        />
                      </div>
                      <div>
                        <label className="mb-1 block text-xs font-medium">Max Wall Clock (秒)</label>
                        <Input
                          type="number"
                          min={1}
                          value={edge.loopControl.maxWallClockSeconds ?? ""}
                          placeholder="如 600"
                          onChange={(e) => setEditingLoopControl(
                            (prev) => ({ ...prev, maxWallClockSeconds: e.target.value ? parseInt(e.target.value) : undefined })
                          )}
                        />
                      </div>
                      <div>
                        <label className="mb-1 block text-xs font-medium">Poll Interval (秒)</label>
                        <Input
                          type="number"
                          min={0}
                          value={edge.loopControl.pollIntervalSeconds ?? ""}
                          placeholder="如 15"
                          onChange={(e) => setEditingLoopControl(
                            (prev) => ({ ...prev, pollIntervalSeconds: e.target.value ? parseInt(e.target.value) : undefined })
                          )}
                        />
                      </div>
                      <div>
                        <label className="mb-1 block text-xs font-medium">On Exhausted (节点 key)</label>
                        <Input
                          value={edge.loopControl.onExhausted ?? ""}
                          placeholder="escalate_to_human"
                          onChange={(e) => setEditingLoopControl(
                            (prev) => ({ ...prev, onExhausted: e.target.value || undefined })
                          )}
                        />
                      </div>
                    </div>
                    <p className="text-xs text-muted-foreground">
                      至少需设置 maxIterations 或 maxWallClockSeconds 之一。耗尽时强制跳转到 onExhausted 节点。
                    </p>
                  </div>
                )}

                <div className="flex justify-end gap-2">
                  <Button
                    type="button"
                    size="sm"
                    variant="outline"
                    onClick={() => setExpandedIndex(null)}
                  >
                    取消
                  </Button>
                  <Button type="button" size="sm" onClick={handleSave}>
                    保存
                  </Button>
                </div>
              </div>
            )}
          </div>
        );
      })}
    </div>
  );
}
