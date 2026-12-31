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
import type { AuthAuditLog } from "@workspace/domains-audit/domain";
import {
  AUTH_AUDIT_EVENT_TYPE_LABELS,
} from "@workspace/domains-audit/domain";

interface AuthAuditsTableProps {
  records: AuthAuditLog[];
  loading: boolean;
  onDetailClick: (record: AuthAuditLog) => void;
  onTraceClick: (traceId: string) => void;
}

function occurredAtText(value: string) {
  return value.replace("T", " ").slice(0, 19);
}

const EVENT_TYPE_LABELS: Record<string, string> = AUTH_AUDIT_EVENT_TYPE_LABELS;

/** 认证与授权审计日志表：事件类型 / 标识 / 终端 / IP + traceId 链路跳转。 */
export function AuthAuditsTable({
  records,
  loading,
  onDetailClick,
  onTraceClick,
}: AuthAuditsTableProps) {
  const isFailure = (eventType: string) =>
    eventType === "LOGIN_FAIL" ||
    eventType === "LOGIN_LOCKED" ||
    eventType === "REFRESH_REJECT";

  return (
    <Table className={records.length === 0 ? "h-full" : undefined}>
      <TableHeader>
        <TableRow>
          <TableHead>发生时间</TableHead>
          <TableHead>事件类型</TableHead>
          <TableHead>审计标识</TableHead>
          <TableHead>用户</TableHead>
          <TableHead>终端 / IP</TableHead>
          <TableHead className="w-28">操作</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <DataTableState
          loading={loading}
          isEmpty={records.length === 0}
          colSpan={6}
          emptyTitle="暂无审计日志"
          emptyDescription="登录/登出/令牌刷新与权限授权（权限检查、资源访问、数据权限、用户作用域）事件会记录到这里。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((record) => (
            <TableRow key={record.id}>
              <TableCell className="whitespace-nowrap font-mono text-[0.8125rem]">
                {occurredAtText(record.occurredAt)}
              </TableCell>
              <TableCell>
                <Badge variant={isFailure(record.eventType) ? "destructive" : "secondary"}>
                  {EVENT_TYPE_LABELS[record.eventType] ?? record.eventType}
                </Badge>
              </TableCell>
              <TableCell className="font-mono text-[0.8125rem]">
                {record.identifier ?? "--"}
              </TableCell>
              <TableCell>{record.username ?? record.userId ?? "--"}</TableCell>
              <TableCell>
                <span className="text-[0.8125rem]">{record.terminal ?? "--"}</span>
                <span className="mx-1 text-muted-foreground">/</span>
                <span className="font-mono text-[0.8125rem]">{record.clientIp ?? "--"}</span>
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
                    onClick={() => onDetailClick(record)}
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
