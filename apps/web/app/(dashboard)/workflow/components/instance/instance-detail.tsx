"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Button } from "@workspace/ui/components/button";
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@workspace/ui/components/dialog";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { StatusBadge } from "../shared/status-badge";
import { DetailSkeleton } from "../shared/loading-states";
import { NodeExecutionCard } from "./node-execution-card";
import { InstanceTimeline } from "./instance-timeline";
import { GlobalContextPanel } from "../context/global-context-panel";
import { fetchWorkflowInstance, approveWorkflowNode, cancelWorkflowInstance, resumeWorkflowInstance } from "@/lib/workflow-api";
import { useBreakpoint, getDialogClassName } from "../shared/responsive-utils";
import { showErrorToast, showSuccessToast, handleError } from "../../lib/error-handler";
import type { WorkflowInstance, WorkflowInstanceNode } from "../../lib/workflow-types";

// ==================== Props ====================

interface InstanceDetailProps {
  instance: WorkflowInstance | null;
  open: boolean;
  onOpenChange: (open: boolean) => void;
  onRefresh?: () => void;
}

// ==================== 主组件 ====================

export function InstanceDetail({ instance: initialInstance, open, onOpenChange, onRefresh }: InstanceDetailProps) {
  const [instance, setInstance] = React.useState<WorkflowInstance | null>(initialInstance);
  const [loading, setLoading] = React.useState(false);
  const [activeTab, setActiveTab] = React.useState("nodes");
  const { isMobile, isTablet } = useBreakpoint();

  // 同步外部 instance 变化
  React.useEffect(() => {
    setInstance(initialInstance);
  }, [initialInstance]);

  // 加载详情
  React.useEffect(() => {
    if (!open || !initialInstance) return;

    const loadDetail = async () => {
      setLoading(true);
      try {
        const detail = await fetchWorkflowInstance(initialInstance.id);
        setInstance(detail);
      } catch (error) {
        showErrorToast(error, "加载详情失败");
      } finally {
        setLoading(false);
      }
    };

    loadDetail();
  }, [open, initialInstance]);

  // 审批节点
  const handleApprove = React.useCallback(
    async (nodeKey: string, approve: boolean, comment?: string) => {
      if (!instance) return;
      const result = await handleError(
        () => approveWorkflowNode(instance.id, nodeKey, { approve, comment }),
        { fallbackMessage: "审批操作失败" }
      );
      if (result) {
        showSuccessToast(approve ? "已同意" : "已驳回");
        const detail = await fetchWorkflowInstance(instance.id);
        setInstance(detail);
        onRefresh?.();
      }
    },
    [instance, onRefresh]
  );

  // 取消实例
  const handleCancel = React.useCallback(async () => {
    if (!instance) return;
    const result = await handleError(
      () => cancelWorkflowInstance(instance.id),
      { fallbackMessage: "取消运行失败" }
    );
    if (result) {
      showSuccessToast("已取消");
      const detail = await fetchWorkflowInstance(instance.id);
      setInstance(detail);
      onRefresh?.();
    }
  }, [instance, onRefresh]);

  // 恢复实例
  const handleResume = React.useCallback(async () => {
    if (!instance) return;
    const result = await handleError(
      () => resumeWorkflowInstance(instance.id),
      { fallbackMessage: "恢复运行失败" }
    );
    if (result) {
      showSuccessToast("已恢复");
      const detail = await fetchWorkflowInstance(instance.id);
      setInstance(detail);
      onRefresh?.();
    }
  }, [instance, onRefresh]);

  // 计算状态统计
  const stats = React.useMemo(() => {
    if (!instance) return null;
    const nodes = instance.nodes || [];
    return {
      total: nodes.length,
      completed: nodes.filter((n) => n.status === "SUCCEEDED").length,
      failed: nodes.filter((n) => n.status === "FAILED").length,
      blocked: nodes.filter((n) => n.status === "BLOCKED").length,
      pending: nodes.filter((n) => n.status === "PENDING").length,
    };
  }, [instance]);

  const canCancel = instance?.status === "RUNNING" || instance?.status === "BLOCKED";
  const canResume = instance?.status === "BLOCKED";

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className={cn("max-w-[95vw]", getDialogClassName(isMobile, isTablet))}>
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            {instance?.name || "运行详情"}
            {instance && <StatusBadge status={instance.status} />}
          </DialogTitle>
          <DialogDescription>
            {instance && (
              <>
                运行号 {instance.id}
                {instance.code && <span className="ml-2">· 流程 {instance.code}</span>}
              </>
            )}
          </DialogDescription>
        </DialogHeader>

        {loading && <DetailSkeleton className="py-4" />}

        {instance && !loading && (
          <div className="flex max-h-[70vh] min-h-0 flex-col">
            {/* 状态统计 */}
            {stats && (
              <div className="mb-4 flex gap-4 text-sm">
                <span className="text-muted-foreground">
                  总计 <span className="font-medium text-foreground">{stats.total}</span> 个节点
                </span>
                <span className="text-emerald-500">
                  完成 {stats.completed}
                </span>
                {stats.failed > 0 && (
                  <span className="text-destructive">
                    失败 {stats.failed}
                  </span>
                )}
                {stats.blocked > 0 && (
                  <span className="text-amber-500">
                    阻塞 {stats.blocked}
                  </span>
                )}
                {stats.pending > 0 && (
                  <span className="text-muted-foreground">
                    待执行 {stats.pending}
                  </span>
                )}
              </div>
            )}

            {/* 操作按钮 */}
            <div className="mb-4 flex gap-2">
              {canCancel && (
                <Button size="sm" variant="outline" onClick={handleCancel}>
                  取消运行
                </Button>
              )}
              {canResume && (
                <Button size="sm" variant="outline" onClick={handleResume}>
                  恢复运行
                </Button>
              )}
            </div>

            <hr className="mb-4 border-border" />

            {/* Tabs */}
            <Tabs value={activeTab} onValueChange={setActiveTab} className="flex-1">
              <TabsList>
                <TabsTrigger value="context">全局上下文</TabsTrigger>
                <TabsTrigger value="nodes">节点执行</TabsTrigger>
                <TabsTrigger value="timeline">事件时间线</TabsTrigger>
              </TabsList>

              {/* 全局上下文 */}
              <TabsContent value="context" className="mt-4">
                <div className="max-h-[50vh] overflow-auto">
                  <GlobalContextPanel instance={instance} />
                </div>
              </TabsContent>

              {/* 节点执行列表 */}
              <TabsContent value="nodes" className="mt-4">
                <div className="max-h-[50vh] space-y-3 overflow-auto">
                  {instance.nodes.map((node) => (
                    <NodeExecutionCard
                      key={node.nodeKey}
                      node={node}
                      onApprove={instance.status === "BLOCKED" ? handleApprove : undefined}
                    />
                  ))}
                </div>
              </TabsContent>

              {/* 事件时间线 */}
              <TabsContent value="timeline" className="mt-4">
                <div className="max-h-[50vh] overflow-auto">
                  <InstanceTimeline events={instance.events || []} />
                </div>
              </TabsContent>
            </Tabs>
          </div>
        )}
      </DialogContent>
    </Dialog>
  );
}

// ==================== 变量展示组件 ====================

interface VariableSectionProps {
  title: string;
  data: Record<string, any>;
}

function VariableSection({ title, data }: VariableSectionProps) {
  return (
    <div>
      <h4 className="mb-2 text-sm font-medium">{title}</h4>
      <pre className="max-h-40 overflow-auto rounded-lg bg-muted/50 p-3 text-xs">
        {JSON.stringify(data, null, 2)}
      </pre>
    </div>
  );
}
