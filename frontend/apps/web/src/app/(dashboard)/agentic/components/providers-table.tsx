"use client";

import { Inbox, Pencil, Trash2 } from "lucide-react";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { Badge } from "@workspace/ui/components/badge";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import type { Provider } from "@workspace/domains-agentic/domain";

interface ProvidersTableProps {
  records: Provider[];
  loading: boolean;
  onEdit: (provider: Provider) => void;
  onDelete: (provider: Provider) => void;
}

export function ProvidersTable({ records, loading, onEdit, onDelete }: ProvidersTableProps) {
  return (
    <Table containerClassName="h-full" className={records.length === 0 ? "h-full" : undefined}>
      <TableHeader>
        <TableRow>
          <TableHead>名称</TableHead>
          <TableHead>Base URL</TableHead>
          <TableHead>默认模型</TableHead>
          <TableHead>状态</TableHead>
          <TableHead className="text-center" fixedRight>
            操作
          </TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <DataTableState
          loading={loading}
          isEmpty={records.length === 0}
          colSpan={5}
          emptyTitle="暂无提供商"
          emptyDescription="还没有配置任何模型提供商，点击「新增提供商」创建。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((provider) => (
            <TableRow key={provider.id}>
              <TableCell className="font-medium">{provider.name}</TableCell>
              <TableCell className="text-muted-foreground">{provider.baseUrl}</TableCell>
              <TableCell>{provider.defaultModel || "-"}</TableCell>
              <TableCell>
                <Badge variant={provider.enabled ? "default" : "secondary"}>
                  {provider.enabled ? "启用" : "禁用"}
                </Badge>
              </TableCell>
              <TableCell fixedRight>
                <div className="flex items-center justify-center gap-1">
                  <TableRowAction
                    icon={<Pencil />}
                    label="编辑"
                    tooltip="编辑"
                    onClick={() => onEdit(provider)}
                  />
                  <TableRowAction
                    icon={<Trash2 />}
                    label="删除"
                    tooltip="删除"
                    className="text-destructive hover:text-destructive"
                    onClick={() => onDelete(provider)}
                  />
                </div>
              </TableCell>
            </TableRow>
          ))}
        </DataTableState>
      </TableBody>
    </Table>
  );
}
