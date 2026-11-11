"use client";

import { Inbox } from "lucide-react";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { Badge } from "@workspace/ui/components/badge";
import { Button } from "@workspace/ui/components/button";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import type { OperationLog } from "@workspace/domains-audit/domain";
import { AUDIT_OPERATION_RESULT_LABELS } from "@workspace/domains-audit/domain";

interface OperationsTableProps {
  records: OperationLog[];
  loading: boolean;
  onDetailClick: (id: string) => void;
  onTraceClick: (traceId: string) => void;
}

function occurredAtText(value: string) {
  return value.replace("T", " ").slice(0, 19);
}

/** 追踪日志表：模块/动作/结果/耗时 + traceId 链路跳转。 */
export function OperationsTable({
  records,
  loading,
  onDetailClick,
  onTraceClick,
}: OperationsTableProps) {
  return (
    <Table className={records.length === 0 ? "h-full" : undefined}>
      <TableHeader>
        <TableRow>
          <TableHead>发生时间</TableHead>
          <TableHead>模块 / 动作</TableHead>
          <TableHead>操作人</TableHead>
          <TableHead>路径</TableHead>
          <TableHead>结果</TableHead>
          <TableHead>耗时</TableHead>
          <TableHead className="w-32">操作</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <DataTableState
          loading={loading}
          isEmpty={records.length === 0}
          colSpan={7}
          emptyTitle="暂无追踪日志"
          emptyDescription="管理端写操作或显式标注 @TraceLog 的方法调用会记录到这里。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((record) => (
            <TableRow key={record.id}>
              <TableCell className="whitespace-nowrap font-mono text-[0.8125rem]">
                {occurredAtText(record.occurredAt)}
              </TableCell>
              <TableCell>
                <div className="flex items-center gap-2">
                  <Badge variant="outline">{record.module}</Badge>
                  <span className="font-mono text-[0.8125rem]">
                    {record.action}
                  </span>
                </div>
              </TableCell>
              <TableCell>{record.username ?? record.userId ?? "--"}</TableCell>
              <TableCell
                className="max-w-72 truncate font-mono text-[0.8125rem]"
                title={record.path ?? undefined}
              >
                {record.path ?? "--"}
              </TableCell>
              <TableCell>
                <Badge
                  variant={
                    record.result === "SUCCESS" ? "secondary" : "destructive"
                  }
                >
                  {AUDIT_OPERATION_RESULT_LABELS[record.result] ??
                    record.result}
                </Badge>
              </TableCell>
              <TableCell className="tabular-nums">
                {record.costMs != null ? `${record.costMs}ms` : "--"}
              </TableCell>
              <TableCell>
                <div className="flex items-center gap-1">
                  {record.traceId ? (
                    <Button
                      variant="link"
                      size="sm"
                      className="h-6 px-1 font-mono text-[0.8125rem]"
                      onClick={() => onTraceClick(record.traceId as string)}
                    >
                      链路
                    </Button>
                  ) : null}
                  <Button
                    variant="link"
                    size="sm"
                    className="h-6 px-1"
                    onClick={() => onDetailClick(record.id)}
                  >
                    详情
                  </Button>
                </div>
              </TableCell>
            </TableRow>
          ))}
        </DataTableState>
      </TableBody>
    </Table>
  );
}
