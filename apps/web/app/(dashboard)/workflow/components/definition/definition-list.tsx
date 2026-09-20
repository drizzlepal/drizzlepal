"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { cn } from "@workspace/ui/lib/utils";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { useConfirm } from "@workspace/ui/components/confirm";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { Pagination } from "@workspace/ui/components/pagination";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { Play, Plus } from "lucide-react";
import { StatusBadge } from "../shared/status-badge";
import { useBreakpoint, getTableConfig } from "../shared/responsive-utils";
import {
  deleteWorkflowDefinition,
  disableWorkflowDefinition,
  publishWorkflowDefinition,
  runWorkflowDefinition,
} from "@/lib/workflow-api";
import { showErrorToast, showSuccessToast, handleError } from "../../lib/error-handler";
import type { WorkflowDefinition } from "../../lib/workflow-types";

// ==================== Props ====================

interface DefinitionListProps {
  definitions: WorkflowDefinition[];
  total: number;
  page: number;
  size: number;
  keyword: string;
  onRefresh: () => void;
  onEdit: (definition: WorkflowDefinition) => void;
  onCreate: () => void;
}

// ==================== 主组件 ====================

export function DefinitionList({
  definitions,
  total,
  page,
  size,
  keyword,
  onRefresh,
  onEdit,
  onCreate,
}: DefinitionListProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [keywordInput, setKeywordInput] = React.useState(keyword);
  const { confirm, ConfirmDialog } = useConfirm();
  const { isMobile, isTablet } = useBreakpoint();
  const tableConfig = getTableConfig(isMobile, isTablet);

  React.useEffect(() => setKeywordInput(keyword), [keyword]);

  // 搜索防抖
  React.useEffect(() => {
    const timer = window.setTimeout(() => {
      if (keywordInput !== keyword) {
        updateParams({ keyword: keywordInput || null, page: 1 });
      }
    }, 350);
    return () => window.clearTimeout(timer);
  }, [keywordInput, keyword]);

  const updateParams = React.useCallback(
    (patch: Record<string, string | number | null>) => {
      const params = new URLSearchParams();
      const values = {
        page: page === 1 ? null : page,
        size: size === 20 ? null : size,
        keyword: keyword || null,
        ...patch,
      };
      Object.entries(values).forEach(([key, value]) => {
        if (value !== null && value !== "" && value !== undefined) params.set(key, String(value));
      });
      router.replace(`${pathname}${params.toString() ? `?${params}` : ""}`, { scroll: false });
    },
    [pathname, keyword, page, size, router]
  );

  // 发布
  const handlePublish = React.useCallback(
    async (definition: WorkflowDefinition) => {
      const result = await handleError(
        () => publishWorkflowDefinition(definition.id),
        { fallbackMessage: "发布失败" }
      );
      if (result) {
        showSuccessToast("流程已发布");
        onRefresh();
      }
    },
    [onRefresh]
  );

  // 停用
  const handleDisable = React.useCallback(
    async (definition: WorkflowDefinition) => {
      const result = await handleError(
        () => disableWorkflowDefinition(definition.id),
        { fallbackMessage: "停用失败" }
      );
      if (result) {
        showSuccessToast("流程已停用");
        onRefresh();
      }
    },
    [onRefresh]
  );

  // 运行
  const handleRun = React.useCallback(
    async (definition: WorkflowDefinition) => {
      const result = await handleError(
        () => runWorkflowDefinition(definition.id),
        { fallbackMessage: "触发运行失败" }
      );
      if (result) {
        showSuccessToast(`流程已触发，运行号 ${result.instanceId?.slice(0, 8)}`);
        router.replace(`${pathname}?tab=instances`);
      }
    },
    [pathname, router]
  );

  // 删除
  const handleDelete = React.useCallback(
    async (definition: WorkflowDefinition) => {
      if (
        !(await confirm({
          title: "删除流程定义",
          description: `确定删除「${definition.name}」吗？`,
          confirmVariant: "destructive",
          confirmText: "删除",
        }))
      )
        return;

      const result = await handleError(
        () => deleteWorkflowDefinition(definition.id),
        { fallbackMessage: "删除失败" }
      );
      if (result) {
        showSuccessToast("流程定义已删除");
        onRefresh();
      }
    },
    [confirm, onRefresh]
  );

  return (
    <>
      <div className="flex flex-col gap-3">
        {/* 工具栏 */}
        <div className="flex items-center gap-2">
          <Input
            value={keywordInput}
            placeholder="搜索流程编码或名称"
            className="max-w-72"
            onChange={(e) => setKeywordInput(e.target.value)}
          />
          <Button variant="outline" onClick={() => updateParams({ keyword: keywordInput || null, page: 1 })}>
            搜索
          </Button>
          <div className="ml-auto">
            <Button onClick={onCreate}>
              <Plus className="size-4" />
              新建流程
            </Button>
          </div>
        </div>

        {/* 表格 */}
        <div className="min-h-0 flex-1 overflow-auto">
          {definitions.length === 0 ? (
            <EmptyState
              title={keyword ? "没有匹配的流程定义" : "还没有流程定义"}
              description={keyword ? "换个关键词试试" : "点击「新建流程」开始编排"}
            />
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>编码</TableHead>
                  <TableHead>名称</TableHead>
                  <TableHead>状态</TableHead>
                  {!tableConfig.hideColumns.includes("nodeCount") && <TableHead>节点</TableHead>}
                  {!isMobile && <TableHead>连线</TableHead>}
                  {!tableConfig.hideColumns.includes("updatedAt") && <TableHead>更新时间</TableHead>}
                  <TableHead className="text-right">操作</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {definitions.map((definition) => (
                  <TableRow key={definition.id}>
                    <TableCell className="font-mono text-xs">{definition.code}</TableCell>
                    <TableCell className="font-medium">{definition.name}</TableCell>
                    <TableCell>
                      <StatusBadge status={definition.status} />
                    </TableCell>
                    {!tableConfig.hideColumns.includes("nodeCount") && (
                      <TableCell>{definition.graph.nodes.length}</TableCell>
                    )}
                    {!isMobile && <TableCell>{definition.graph.edges.length}</TableCell>}
                    {!tableConfig.hideColumns.includes("updatedAt") && (
                      <TableCell className="text-xs text-muted-foreground">
                        {definition.updatedAt ? formatTime(definition.updatedAt) : "-"}
                      </TableCell>
                    )}
                    <TableCell className="text-right">
                      <div className="flex items-center justify-end gap-1">
                        <Button size="sm" variant="ghost" onClick={() => onEdit(definition)}>
                          编辑
                        </Button>
                        {definition.status === "ENABLED" ? (
                          <Button size="sm" variant="ghost" onClick={() => handleDisable(definition)}>
                            停用
                          </Button>
                        ) : (
                          <Button size="sm" variant="ghost" onClick={() => handlePublish(definition)}>
                            {definition.status === "DISABLED" ? "重新发布" : "发布"}
                          </Button>
                        )}
                        <Button
                          size="sm"
                          variant="ghost"
                          disabled={definition.status !== "ENABLED"}
                          onClick={() => handleRun(definition)}
                        >
                          <Play className="size-3.5" />
                          运行
                        </Button>
                        {!isMobile && (
                          <Button size="sm" variant="ghost" onClick={() => handleDelete(definition)}>
                            删除
                          </Button>
                        )}
                      </div>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </div>

        {/* 分页 */}
        <Pagination
          total={total}
          page={page}
          pageSize={size}
          itemsText="条定义"
          onPageChange={(page) => updateParams({ page })}
          onPageSizeChange={(size) => updateParams({ size, page: 1 })}
        />
      </div>

      <ConfirmDialog />
    </>
  );
}

// ==================== 工具函数 ====================

function formatTime(timestamp: string): string {
  try {
    const date = new Date(timestamp);
    return date.toLocaleString("zh-CN", {
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
    });
  } catch {
    return timestamp;
  }
}
