import { Inbox, Pencil, Trash2 } from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import type { AdminResource } from "@workspace/domains-auth/domain";
import { TYPE_LABELS } from "./resource-form";

interface ResourcesTableProps {
  records: AdminResource[];
  loading: boolean;
  onEdit: (resource: AdminResource) => void;
  onDelete: (resource: AdminResource) => void;
}

export function ResourcesTable({
  records,
  loading,
  onEdit,
  onDelete,
}: ResourcesTableProps) {
  return (
    <Table className={records.length === 0 ? "h-full" : undefined}>
      <TableHeader>
        <TableRow>
          <TableHead>资源编码</TableHead>
          <TableHead>资源名称</TableHead>
          <TableHead>类型</TableHead>
          <TableHead className="text-center" fixedRight>
            操作
          </TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <DataTableState
          loading={loading}
          isEmpty={records.length === 0}
          colSpan={4}
          emptyTitle="暂无数据"
          emptyDescription="当前没有可展示的资源，试试调整筛选条件或新建。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((resource) => (
            <TableRow key={resource.id}>
              <TableCell className="font-mono text-[0.8125rem]">
                {resource.id}
              </TableCell>
              <TableCell className="font-medium">{resource.name}</TableCell>
              <TableCell>
                <Badge
                  variant={resource.type === "API" ? "default" : "secondary"}
                >
                  {TYPE_LABELS[resource.type]}
                </Badge>
              </TableCell>
              <TableCell fixedRight>
                <div className="flex items-center justify-center gap-1">
                  <TableRowAction
                    icon={<Pencil />}
                    label="编辑"
                    tooltip="编辑"
                    onClick={() => onEdit(resource)}
                  />
                  <TableRowAction
                    icon={<Trash2 />}
                    label="删除"
                    tooltip="删除"
                    className="text-destructive hover:text-destructive"
                    onClick={() => onDelete(resource)}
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
