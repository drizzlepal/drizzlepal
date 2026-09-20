"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Textarea } from "@workspace/ui/components/textarea";
import { X, GitBranch } from "lucide-react";
import type { WorkflowEdgeSpec } from "../../lib/workflow-types";

// ==================== Props ====================

interface EdgeConfigPanelProps {
  edge: WorkflowEdgeSpec | null;
  sourceNodeName?: string;
  targetNodeName?: string;
  onSave: (condition: string) => void;
  onDelete: () => void;
  onClose: () => void;
}

// ==================== 主组件 ====================

export function EdgeConfigPanel({
  edge,
  sourceNodeName,
  targetNodeName,
  onSave,
  onDelete,
  onClose,
}: EdgeConfigPanelProps) {
  const [condition, setCondition] = React.useState(edge?.condition ?? "");

  // 同步外部 edge 变化
  React.useEffect(() => {
    setCondition(edge?.condition ?? "");
  }, [edge?.condition]);

  if (!edge) return null;

  const handleSave = () => {
    onSave(condition.trim());
  };

  return (
    <div className="absolute bottom-3 left-3 z-10 w-96 rounded-xl border bg-background p-4 shadow-lg">
      {/* 头部 */}
      <div className="mb-3 flex items-center justify-between">
        <div className="flex items-center gap-2">
          <GitBranch className="size-4 text-muted-foreground" />
          <span className="text-sm font-medium">连线配置</span>
        </div>
        <Button type="button" size="icon" variant="ghost" className="size-6" onClick={onClose}>
          <X className="size-4" />
        </Button>
      </div>

      {/* 连线信息 */}
      <div className="mb-3 text-xs text-muted-foreground">
        {sourceNodeName || edge.from} → {targetNodeName || edge.to}
      </div>

      {/* 条件配置 */}
      <div className="space-y-2">
        <label className="text-sm font-medium">
          条件表达式
          <span className="ml-1 text-xs text-muted-foreground">(SpEL)</span>
        </label>
        <Textarea
          value={condition}
          placeholder={'例如：steps.APPROVE.output.approve == true'}
          rows={3}
          onChange={(e) => setCondition(e.target.value)}
        />
        <p className="text-xs text-muted-foreground">
          留空表示无条件通过。使用 SpEL 表达式，可用变量：
        </p>
        <ul className="text-xs text-muted-foreground">
          <li>• <code className="font-mono">input.xxx</code> - 输入参数</li>
          <li>• <code className="font-mono">variables.xxx</code> - 流程变量</li>
          <li>• <code className="font-mono">steps.xxx.output.yyy</code> - 节点输出</li>
        </ul>
      </div>

      {/* 操作按钮 */}
      <div className="mt-4 flex items-center justify-between">
        <Button type="button" size="sm" variant="ghost" onClick={onDelete}>
          删除连线
        </Button>
        <div className="flex gap-2">
          <Button type="button" size="sm" variant="outline" onClick={onClose}>
            取消
          </Button>
          <Button type="button" size="sm" onClick={handleSave}>
            保存
          </Button>
        </div>
      </div>
    </div>
  );
}

// ==================== 条件预览 ====================

interface EdgeConditionPreviewProps {
  condition?: string | null;
  className?: string;
}

export function EdgeConditionPreview({ condition, className }: EdgeConditionPreviewProps) {
  if (!condition) return null;

  return (
    <div className={cn("rounded bg-muted/50 px-2 py-1 text-xs font-mono", className)}>
      {condition}
    </div>
  );
}
