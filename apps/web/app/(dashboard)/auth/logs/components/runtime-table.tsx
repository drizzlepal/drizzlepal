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
import type { RuntimeLog } from "@workspace/domains-audit/domain";

interface RuntimeTableProps {
  records: RuntimeLog[];
  loading: boolean;
  levelFilter?: string;
  onLevelFilterChange: (level?: string) => void;
  onDetailClick: (record: RuntimeLog) => void;
  onTraceClick: (traceId: string) => void;
}

function occurredAtText(value: string) {
  return value.replace("T", " ").slice(0, 19);
}

/** 运行日志表：WARN/ERROR 级别事件 + 服务 / Logger / 消息摘要。 */
export function RuntimeTable({
  records,
  loading,
  levelFilter,
  onLevelFilterChange,
  onDetailClick,
  onTraceClick,
}: RuntimeTableProps) {
  return (
    <div className="flex min-h-0 flex-1 flex-col gap-2">
      <div className="flex items-center gap-2">
        <Select
          value={levelFilter ?? "all"}
          onValueChange={(value) =>
            onLevelFilterChange(value === "all" ? undefined : value)
          }
        >
          <SelectTrigger className="w-32">
            <SelectValue placeholder="级别筛选" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="all">全部级别</SelectItem>
            <SelectItem value="WARN">WARN</SelectItem>
            <SelectItem value="ERROR">ERROR</SelectItem>
          </SelectContent>
        </Select>
        {levelFilter ? (
          <Button variant="ghost" size="sm" onClick={() => onLevelFilterChange(undefined)}>
            清除筛选
          </Button>
        ) : null}
      </div>

      <Table className={records.length === 0 ? "h-full" : undefined}>
        <TableHeader>
          <TableRow>
            <TableHead>发生时间</TableHead>
            <TableHead>级别</TableHead>
            <TableHead>服务</TableHead>
            <TableHead>Logger</TableHead>
            <TableHead>消息</TableHead>
            <TableHead className="w-28">操作</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          <DataTableState
            loading={loading}
            isEmpty={records.length === 0}
            colSpan={6}
            emptyTitle="暂无运行日志"
            emptyDescription="各服务的 WARN/ERROR 运行日志在采集 Appender 挂载后记录到这里。"
            emptyIcon={<Inbox className="text-muted-foreground" />}
          >
            {records.map((record) => (
              <TableRow key={record.id}>
                <TableCell className="whitespace-nowrap font-mono text-[0.8125rem]">
                  {occurredAtText(record.occurredAt)}
                </TableCell>
                <TableCell>
                  <Badge variant={record.level === "ERROR" ? "destructive" : "secondary"}>
                    {record.level}
                  </Badge>
                </TableCell>
                <TableCell className="font-mono text-[0.8125rem]">
                  {record.service ?? "--"}
                </TableCell>
                <TableCell
                  className="max-w-64 truncate font-mono text-[0.8125rem]"
                  title={record.logger ?? undefined}
                >
                  {record.logger ?? "--"}
                </TableCell>
                <TableCell className="max-w-80 truncate" title={record.message ?? undefined}>
                  {record.message ?? "--"}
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
