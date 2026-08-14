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
import { DataTableState } from "@/components/data-table-state";
import type { AdminPermission } from "@workspace/domains-auth/domain";

interface PermissionsTableProps {
  records: AdminPermission[];
  loading: boolean;
  resourceLabel: (id: string) => string;
  onEdit: (permission: AdminPermission) => void;
  onDelete: (permission: AdminPermission) => void;
}

export function PermissionsTable({
  records,
  loading,
  resourceLabel,
  onEdit,
  onDelete,
}: PermissionsTableProps) {
  return (
    <Table
      containerClassName="h-full"
      className={records.length === 0 ? "h-full" : undefined}
    >
      <TableHeader>
        <TableRow>
          <TableHead>权限编码</TableHead>
          <TableHead>权限名称</TableHead>
          <TableHead>资源</TableHead>
          <TableHead className="text-right">操作</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <DataTableState
          loading={loading}
          isEmpty={records.length === 0}
          colSpan={4}
          emptyTitle="暂无数据"
          emptyDescription="当前没有可展示的权限，试试调整筛选条件或新建。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((permission) => (
            <TableRow key={permission.id}>
              <TableCell className="font-mono text-[0.8125rem]">
                {permission.id}
              </TableCell>
              <TableCell className="font-medium">{permission.name}</TableCell>
              <TableCell>
                <div className="flex max-w-64 flex-wrap gap-1">
                  {(permission.resourceIds ?? []).length === 0 ? (
                    <span className="text-muted-foreground">-</span>
                  ) : (
                    permission.resourceIds.map((resourceId) => (
                      <span
                        key={resourceId}
                        className="rounded-full border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground"
                      >
                        {resourceLabel(resourceId)}
                      </span>
                    ))
                  )}
                </div>
              </TableCell>
              <TableCell>
                <div className="flex items-center justify-end gap-1">
                  <TableRowAction
                    icon={<Pencil />}
                    label="编辑"
                    tooltip="编辑"
                    onClick={() => onEdit(permission)}
                  />
                  <TableRowAction
                    icon={<Trash2 />}
                    label="删除"
                    tooltip="删除"
                    className="text-destructive hover:text-destructive"
                    onClick={() => onDelete(permission)}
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
