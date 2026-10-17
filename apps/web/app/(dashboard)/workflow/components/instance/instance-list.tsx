"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { useConfirm } from "@workspace/ui/components/confirm";
import { Button } from "@workspace/ui/components/button";
import { Pagination } from "@workspace/ui/components/pagination";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { Square } from "lucide-react";
import { StatusBadge } from "../shared/status-badge";
import { RefreshButton } from "../shared/loading-states";
import { InstanceDetail } from "./instance-detail";
import { fetchWorkflowInstances, cancelWorkflowInstance } from "@/lib/workflow-api";
import { showErrorToast, showSuccessToast, handleError } from "../../lib/error-handler";
import type { WorkflowInstance, WorkflowInstanceStatus } from "../../lib/workflow-types";

// ==================== Props ====================

interface InstanceListProps {
  className?: string;
}

// ==================== 主组件 ====================

export function InstanceList({ className }: InstanceListProps) {
  const [instances, setInstances] = React.useState<WorkflowInstance[]>([]);
  const [total, setTotal] = React.useState(0);
  const [page, setPage] = React.useState(1);
  const [loading, setLoading] = React.useState(false);
  const [selectedInstance, setSelectedInstance] = React.useState<WorkflowInstance | null>(null);
  const [detailOpen, setDetailOpen] = React.useState(false);
  const { confirm, ConfirmDialog } = useConfirm();

  const pageSize = 20;

  // 加载数据
  const loadInstances = React.useCallback(async (currentPage: number) => {
    setLoading(true);
    const result = await handleError(
      () => fetchWorkflowInstances({ page: currentPage, size: pageSize }),
      { fallbackMessage: "加载运行记录失败" }
    );
    if (result) {
      setInstances(result.records);
      setTotal(result.total);
    }
    setLoading(false);
  }, []);

  // 初始加载
  React.useEffect(() => {
    loadInstances(page);
  }, [page, loadInstances]);

  // 定时刷新
  React.useEffect(() => {
    const timer = window.setInterval(() => {
      // 只在有运行中的实例时刷新
      if (instances.some((i) => i.status === "RUNNING" || i.status === "BLOCKED")) {
        loadInstances(page);
      }
    }, 5000);
    return () => window.clearInterval(timer);
  }, [instances, page, loadInstances]);

  // 打开详情
  const handleOpenDetail = React.useCallback((instance: WorkflowInstance) => {
    setSelectedInstance(instance);
    setDetailOpen(true);
  }, []);

  // 取消实例
  const handleCancel = React.useCallback(
    async (instance: WorkflowInstance) => {
      if (
        !(await confirm({
          title: "取消运行",
          description: `确定取消「${instance.name}」的运行吗？`,
          confirmVariant: "destructive",
          confirmText: "取消",
        }))
      )
        return;

      const result = await handleError(
        () => cancelWorkflowInstance(instance.id),
        { fallbackMessage: "取消运行失败" }
      );
      if (result) {
        showSuccessToast("运行已取消");
        loadInstances(page);
      }
    },
    [confirm, loadInstances, page]
  );

  // 刷新详情后更新列表
  const handleDetailRefresh = React.useCallback(() => {
    loadInstances(page);
  }, [loadInstances, page]);

  return (
    <>
      <div className={cn("flex h-full min-h-0 flex-col gap-4 p-4", className)}>
        {/* 头部 */}
        <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
          <div>
            <h1 className="text-dp-lg font-semibold">运行记录</h1>
            <p className="mt-1 text-dp-md text-muted-foreground">
              流程运行实例与节点执行进度，运行中的记录每 5 秒自动刷新
            </p>
          </div>
          <RefreshButton onClick={() => loadInstances(page)} loading={loading} />
        </div>

        <div className="flex items-center justify-between gap-4">
          <p className="text-dp-sm text-muted-foreground">共 {total} 次运行</p>
          <Pagination
            className="flex-1"
            total={total}
            page={page}
            pageSize={pageSize}
            itemsText="条运行"
            showPageSize={false}
            onPageChange={setPage}
          />
        </div>

        {/* 表格 */}
        <div className="min-h-0 flex-1">
          <Table
            containerClassName="h-full"
            className={instances.length === 0 ? "h-full overflow-auto" : undefined}
          >
            <TableHeader>
              <TableRow>
                <TableHead>运行号</TableHead>
                <TableHead>流程</TableHead>
                <TableHead>状态</TableHead>
                <TableHead>节点进度</TableHead>
                <TableHead>开始时间</TableHead>
                <TableHead>结束时间</TableHead>
                <TableHead className="text-right">操作</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              <DataTableState
                loading={loading && instances.length === 0}
                isEmpty={instances.length === 0}
                colSpan={7}
                emptyTitle="暂无运行记录"
                emptyDescription="在「流程定义」中点击运行后在这里查看"
              >
                {instances.map((instance) => (
                  <TableRow key={instance.id}>
                    <TableCell className="font-mono text-xs">{instance.id.slice(0, 8)}</TableCell>
                    <TableCell>
                      <div className="font-medium">{instance.name}</div>
                      <div className="font-mono text-xs text-muted-foreground">{instance.code}</div>
                    </TableCell>
                    <TableCell>
                      <StatusBadge status={instance.status} />
                    </TableCell>
                    <TableCell>
                      <NodeProgress instance={instance} />
                    </TableCell>
                    <TableCell className="text-xs text-muted-foreground">
                      {instance.startedAt ? formatTime(instance.startedAt) : "-"}
                    </TableCell>
                    <TableCell className="text-xs text-muted-foreground">
                      {instance.finishedAt ? formatTime(instance.finishedAt) : "-"}
                    </TableCell>
                    <TableCell className="text-right">
                      <div className="flex items-center justify-end gap-1">
                        <Button size="sm" variant="ghost" onClick={() => handleOpenDetail(instance)}>
                          详情
                        </Button>
                        {(instance.status === "RUNNING" || instance.status === "BLOCKED") && (
                          <Button size="sm" variant="ghost" onClick={() => handleCancel(instance)}>
                            <Square className="size-3.5" />
                            取消
                          </Button>
                        )}
                      </div>
                    </TableCell>
                  </TableRow>
                ))}
              </DataTableState>
            </TableBody>
          </Table>
        </div>
      </div>

      {/* 详情弹窗 */}
      <InstanceDetail
        instance={selectedInstance}
        open={detailOpen}
        onOpenChange={setDetailOpen}
        onRefresh={handleDetailRefresh}
      />

      <ConfirmDialog />
    </>
  );
}

// ==================== 节点进度组件 ====================

function NodeProgress({ instance }: { instance: WorkflowInstance }) {
  const nodes = instance.nodes || [];
  if (nodes.length === 0) return <span className="text-xs text-muted-foreground">-</span>;

  const completed = nodes.filter((n) => n.status === "SUCCEEDED").length;
  const failed = nodes.filter((n) => n.status === "FAILED").length;

  return (
    <div className="flex items-center gap-2">
      <div className="h-1.5 w-16 overflow-hidden rounded-full bg-muted">
        <div
          className={cn(
            "h-full rounded-full transition-all",
            failed > 0 ? "bg-destructive" : "bg-emerald-500"
          )}
          style={{ width: `${(completed / nodes.length) * 100}%` }}
        />
      </div>
      <span className="text-xs text-muted-foreground">
        {completed}/{nodes.length}
        {failed > 0 && <span className="ml-1 text-destructive">({failed}失败)</span>}
      </span>
    </div>
  );
}

// ==================== 工具函数 ====================

function formatTime(timestamp: string): string {
  try {
    const date = new Date(timestamp);
    return date.toLocaleString("zh-CN", {
      month: "2-digit",
      day: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
    });
  } catch {
    return timestamp;
  }
}
