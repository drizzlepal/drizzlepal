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
import { Tag } from "@workspace/business-ui/components/tag";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import type { AdminResource } from "@workspace/domains-auth/domain";
import { TYPE_LABELS } from "./resource-form";
import { Permission, useHasResource } from "@/components/permission";

interface ResourcesTableProps {
  records: AdminResource[];
  loading: boolean;
  tagNames: Record<string, string>;
  tagColors: Record<string, string | null>;
  onEdit: (resource: AdminResource) => void;
  onDelete: (resource: AdminResource) => void;
}

export function ResourcesTable({
  records,
  loading,
  tagNames,
  tagColors,
  onEdit,
  onDelete,
}: ResourcesTableProps) {
  const canDeleteBuiltIn = useHasResource("button.admin.builtin.delete");
  return (
    <Table className={records.length === 0 ? "h-full" : undefined}>
      <TableHeader>
        <TableRow>
          <TableHead>资源编码</TableHead>
          <TableHead>资源名称</TableHead>
          <TableHead>类型</TableHead>
          <TableHead>标签</TableHead>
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
          emptyTitle="暂无数据"
          emptyDescription="当前没有可展示的资源，试试调整筛选条件或新建。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((resource) => (
            <TableRow key={resource.id}>
              <TableCell className="font-mono text-[0.8125rem]">
                {resource.id}
              </TableCell>
              <TableCell className="font-medium">
                <span className="inline-flex items-center gap-2">
                  {resource.name}
                  {resource.builtIn && (
                    <span className="rounded-full border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground">
                      内置
                    </span>
                  )}
                </span>
              </TableCell>
              <TableCell>
                <Badge
                  variant={resource.type === "API" ? "default" : "secondary"}
                >
                  {TYPE_LABELS[resource.type]}
                </Badge>
              </TableCell>
              <TableCell>
                {resource.tagId ? (
                  <Tag
                    name={tagNames[resource.tagId] ?? resource.tagId}
                    color={tagColors[resource.tagId]}
                  />
                ) : (
                  <span className="text-muted-foreground">—</span>
                )}
              </TableCell>
              <TableCell fixedRight>
                <div className="flex items-center justify-center gap-1">
                  <Permission resource="button.admin.resources.update">
                    <TableRowAction
                      icon={<Pencil />}
                      label="编辑"
                      tooltip="编辑"
                      onClick={() => onEdit(resource)}
                    />
                  </Permission>
                  {(!resource.builtIn || canDeleteBuiltIn) && (
                    <Permission resource="button.admin.resources.delete">
                      <TableRowAction
                        icon={<Trash2 />}
                        label="删除"
                        tooltip="删除"
                        className="text-destructive hover:text-destructive"
                        onClick={() => onDelete(resource)}
                      />
                    </Permission>
                  )}
                </div>
              </TableCell>
            </TableRow>
          ))}
        </DataTableState>
      </TableBody>
    </Table>
  );
}
