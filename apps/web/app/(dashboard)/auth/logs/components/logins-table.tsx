"use client";

import { Inbox } from "lucide-react";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import { Badge } from "@workspace/ui/components/badge";
import { Button } from "@workspace/ui/components/button";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import type { LoginLog } from "@workspace/domains-audit/domain";
import {
  LOGIN_AUDIT_EVENT_TYPES,
  LOGIN_AUDIT_EVENT_TYPE_LABELS,
} from "@workspace/domains-audit/domain";

interface LoginsTableProps {
  records: LoginLog[];
  loading: boolean;
  eventTypeFilter?: string;
  onEventTypeFilterChange: (eventType?: string) => void;
  onDetailClick: (record: LoginLog) => void;
  onTraceClick: (traceId: string) => void;
}

function occurredAtText(value: string) {
  return value.replace("T", " ").slice(0, 19);
}

const EVENT_TYPE_LABELS: Record<string, string> = LOGIN_AUDIT_EVENT_TYPE_LABELS;

/** 登录日志表：事件类型 / 标识 / 终端 / IP + traceId 链路跳转。 */
export function LoginsTable({
  records,
  loading,
  eventTypeFilter,
  onEventTypeFilterChange,
  onDetailClick,
  onTraceClick,
}: LoginsTableProps) {
  const isFailure = (eventType: string) =>
    eventType === "LOGIN_FAIL" ||
    eventType === "LOGIN_LOCKED" ||
    eventType === "REFRESH_REJECT";

  return (
    <div className="flex min-h-0 flex-1 flex-col gap-2">
      <div className="flex items-center gap-2">
        <Select
          value={eventTypeFilter ?? "all"}
          onValueChange={(value) =>
            onEventTypeFilterChange(value === "all" ? undefined : value)
          }
        >
          <SelectTrigger className="w-44">
            <SelectValue placeholder="事件类型" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="all">全部事件</SelectItem>
            {LOGIN_AUDIT_EVENT_TYPES.map((value) => (
              <SelectItem key={value} value={value}>
                {EVENT_TYPE_LABELS[value]}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        {eventTypeFilter ? (
          <Button variant="ghost" size="sm" onClick={() => onEventTypeFilterChange(undefined)}>
            清除筛选
          </Button>
        ) : null}
      </div>

      <Table className={records.length === 0 ? "h-full" : undefined}>
        <TableHeader>
          <TableRow>
            <TableHead>发生时间</TableHead>
            <TableHead>事件类型</TableHead>
            <TableHead>登录标识</TableHead>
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
            emptyTitle="暂无登录日志"
            emptyDescription="登录成功/失败/锁定、登出与刷新令牌拒绝事件会记录到这里。"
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
    </div>
  );
}
