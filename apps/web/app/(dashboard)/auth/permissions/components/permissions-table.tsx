import { useState } from "react";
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
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import type { AdminPermission } from "@workspace/domains-auth/domain";
import { Permission, useHasResource } from "@/components/permission";
import { DetailListDrawer } from "@/components/detail-list-drawer";
import { TagGroupDetailCell } from "@/components/tag-group-detail-cell";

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
  const canDeleteBuiltIn = useHasResource("button.admin.builtin.delete");
  const [resourcesPermission, setResourcesPermission] =
    useState<AdminPermission | null>(null);
  return (
    <>
      <Table
        containerClassName="h-full"
        className={records.length === 0 ? "h-full" : undefined}
      >
        <TableHeader>
          <TableRow>
            <TableHead>权限编码</TableHead>
            <TableHead>权限名称</TableHead>
            <TableHead>资源</TableHead>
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
            emptyDescription="当前没有可展示的权限，试试调整筛选条件或新建。"
            emptyIcon={<Inbox className="text-muted-foreground" />}
          >
            {records.map((permission) => (
              <TableRow key={permission.id}>
                <TableCell className="font-mono text-[0.8125rem]">
                  {permission.id}
                </TableCell>
                <TableCell className="font-medium">
                  <span className="inline-flex items-center gap-2">
                    {permission.name}
                    {permission.builtIn && (
                      <span className="rounded-full border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground">
                        内置
                      </span>
                    )}
                  </span>
                </TableCell>
                <TableCell>
                  {(permission.resourceIds ?? []).length === 0 ? (
                    <span className="text-muted-foreground">-</span>
                  ) : (
                    <TagGroupDetailCell
                      tags={permission.resourceIds.map((id) => ({
                        name: resourceLabel(id),
                      }))}
                      className="max-w-64"
                      onOpen={() => setResourcesPermission(permission)}
                    />
                  )}
                </TableCell>
                <TableCell fixedRight>
                  <div className="flex items-center justify-center gap-1">
                    <Permission resource="button.admin.permissions.update">
                      <TableRowAction
                        icon={<Pencil />}
                        label="编辑"
                        tooltip="编辑"
                        onClick={() => onEdit(permission)}
                      />
                    </Permission>
                    {(!permission.builtIn || canDeleteBuiltIn) && (
                      <Permission resource="button.admin.permissions.delete">
                        <TableRowAction
                          icon={<Trash2 />}
                          label="删除"
                          tooltip="删除"
                          className="text-destructive hover:text-destructive"
                          onClick={() => onDelete(permission)}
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

      <DetailListDrawer
        open={resourcesPermission !== null}
        onOpenChange={(open) => {
          if (!open) setResourcesPermission(null);
        }}
        title="权限资源"
        description={
          resourcesPermission
            ? `${resourcesPermission.name}（${resourcesPermission.id}）绑定的资源`
            : ""
        }
        items={(resourcesPermission?.resourceIds ?? []).map((id) => ({
          id,
          name: resourceLabel(id),
        }))}
        emptyText="该权限未绑定资源。"
      />
    </>
  );
}
