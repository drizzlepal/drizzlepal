"use client";

/**
 * 连线配置侧边栏：包装 EdgeListPanel，提供标题栏与关闭按钮。
 * 由 FlowgramEditor 在 showEdgePanel 打开时渲染。
 */
import { X } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import type { LoopControl, WorkflowEdgeSpec, WorkflowNodeSpec } from "@workspace/domains-workflow/domain";
import { EdgeListPanel } from "../edge-list-panel";

interface EdgeSidebarProps {
  edges: WorkflowEdgeSpec[];
  nodes: WorkflowNodeSpec[];
  onClose: () => void;
  onEdgeUpdate: (index: number, condition: string) => void;
  onEdgeDelete: (index: number) => void;
  onLoopControlUpdate: (index: number, loopControl: LoopControl | null) => void;
}

export function EdgeSidebar({
  edges,
  nodes,
  onClose,
  onEdgeUpdate,
  onEdgeDelete,
  onLoopControlUpdate,
}: EdgeSidebarProps) {
  return (
    <div className="w-80 border-r bg-background p-3 overflow-auto">
      <div className="mb-3 flex items-center justify-between">
        <h3 className="text-sm font-medium">连线配置</h3>
        <Button
          type="button"
          size="icon"
          variant="ghost"
          className="size-6"
          onClick={onClose}
        >
          <X className="size-4" />
        </Button>
      </div>
      <EdgeListPanel
        edges={edges}
        nodes={nodes}
        onEdgeUpdate={onEdgeUpdate}
        onEdgeDelete={onEdgeDelete}
        onLoopControlUpdate={onLoopControlUpdate}
      />
    </div>
  );
}
