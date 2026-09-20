"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Badge } from "@workspace/ui/components/badge";
import { NodeTypeIcon, NODE_TYPE_LABELS } from "../shared/workflow-icons";
import { StatusBadge } from "../shared/status-badge";
import type {
  WorkflowInstanceNode,
  WorkflowNodeType,
  WorkflowNodeStatus,
} from "../../lib/workflow-types";

// ==================== 节点执行卡片 ====================

interface NodeExecutionCardProps {
  node: WorkflowInstanceNode;
  onApprove?: (nodeKey: string, approve: boolean, comment?: string) => void;
  className?: string;
}

export function NodeExecutionCard({ node, onApprove, className }: NodeExecutionCardProps) {
  const [comment, setComment] = React.useState("");
  const isBlocked = node.status === "BLOCKED";
  const isManual = node.nodeType === "MANUAL";

  const handleApprove = () => {
    onApprove?.(node.nodeKey, true, comment.trim() || "网页审批");
    setComment("");
  };

  const handleReject = () => {
    onApprove?.(node.nodeKey, false, comment.trim() || "网页驳回");
    setComment("");
  };

  return (
    <div
      className={cn(
        "rounded-xl border p-4 transition-colors",
        isBlocked && "border-amber-500/40 bg-amber-500/5",
        node.status === "FAILED" && "border-destructive/40 bg-destructive/5",
        className
      )}
    >
      {/* 头部：节点信息 */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <NodeTypeIcon type={node.nodeType} />
          <div>
            <div className="flex items-center gap-2">
              <span className="font-medium">{node.nodeName}</span>
              <span className="font-mono text-xs text-muted-foreground">{node.nodeKey}</span>
            </div>
            <div className="text-xs text-muted-foreground">
              {NODE_TYPE_LABELS[node.nodeType]}
              {node.attempts !== undefined && node.attempts > 1 && (
                <span className="ml-2">（第 {node.attempts} 次尝试）</span>
              )}
            </div>
          </div>
        </div>
        <StatusBadge status={node.status} />
      </div>

      {/* 错误信息 */}
      {node.error && (
        <div className="mt-3 rounded-lg bg-destructive/10 px-3 py-2 text-sm text-destructive">
          {node.error}
        </div>
      )}

      {/* 输出结果 */}
      {node.output && Object.keys(node.output).length > 0 && (
        <div className="mt-3">
          <div className="mb-1 text-xs font-medium text-muted-foreground">输出结果</div>
          <pre className="max-h-40 overflow-auto rounded-lg bg-muted/50 p-3 text-xs">
            {JSON.stringify(node.output, null, 2)}
          </pre>
        </div>
      )}

      {/* 人工审批操作 */}
      {isBlocked && isManual && onApprove && (
        <div className="mt-4 space-y-3">
          <Input
            value={comment}
            placeholder="审批意见（可选）"
            onChange={(e) => setComment(e.target.value)}
          />
          <div className="flex gap-2">
            <Button size="sm" variant="default" onClick={handleApprove}>
              同意
            </Button>
            <Button size="sm" variant="outline" onClick={handleReject}>
              驳回
            </Button>
          </div>
        </div>
      )}

      {/* 其他阻塞状态提示 */}
      {isBlocked && !isManual && (
        <div className="mt-3 text-xs text-muted-foreground">
          等待可用的审批节点...
        </div>
      )}
    </div>
  );
}
