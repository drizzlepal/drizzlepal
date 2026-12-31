import { useState } from "react";
import { Inbox, Pencil, Power, Trash2 } from "lucide-react";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { AuthStatusBadge as StatusBadge } from "@workspace/business-ui/components/status-badge";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import type { AdminRole } from "@workspace/domains-auth/domain";
import { Permission, useHasResource } from "@/components/permission";
import { DetailListDrawer } from "@/components/detail-list-drawer";
import { TagGroupDetailCell } from "@/components/tag-group-detail-cell";

type RoleTransition = "activate" | "deactivate";

interface RolesTableProps {
  records: AdminRole[];
  loading: boolean;
  permissionName: (id: string) => string;
  onEdit: (role: AdminRole) => void;
  onDelete: (role: AdminRole) => void;
  onTransition?: (role: AdminRole, action: RoleTransition) => void;
}

export function RolesTable({
  records,
  loading,
  permissionName,
  onEdit,
  onDelete,
  onTransition,
}: RolesTableProps) {
  const canDeleteBuiltIn = useHasResource("button.admin.builtin.delete");
  const [permissionsRole, setPermissionsRole] = useState<AdminRole | null>(
    null,
  );
  const renderTransitionActions = (role: AdminRole) => {
    if (!onTransition) return null;
    if (role.status === "ACTIVE") {
      return (
        <TableRowAction
          icon={<Power />}
          label="停用"
          tooltip="停用"
          onClick={() => onTransition(role, "deactivate")}
        />
      );
    }
    if (role.status === "INACTIVE") {
      return (
        <TableRowAction
          icon={<Power />}
          label="启用"
          tooltip="启用"
          onClick={() => onTransition(role, "activate")}
        />
      );
    }
    return null;
  };
  return (
    <>
      <Table
        containerClassName="h-full"
        className={records.length === 0 ? "h-full" : undefined}
      >
        <TableHeader>
          <TableRow>
            <TableHead>角色编码</TableHead>
            <TableHead>角色名称</TableHead>
            <TableHead>权限</TableHead>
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
            emptyTitle="暂无数据"
            emptyDescription="当前没有可展示的角色，试试调整筛选条件或新建。"
            emptyIcon={<Inbox className="text-muted-foreground" />}
          >
            {records.map((role) => (
              <TableRow key={role.id}>
                <TableCell className="font-mono text-[0.8125rem]">
                  {role.id}
                </TableCell>
                <TableCell className="font-medium">
                  <span className="inline-flex items-center gap-2">
                    {role.name}
                    {role.builtIn && (
                      <span className="rounded-full border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground">
                        内置
                      </span>
                    )}
                  </span>
                </TableCell>
                <TableCell>
                  {(role.permissionIds ?? []).length === 0 ? (
                    <span className="text-muted-foreground">-</span>
                  ) : (
                    <TagGroupDetailCell
                      tags={role.permissionIds.map((permissionId) => ({
                        name: permissionName(permissionId),
                      }))}
                      className="max-w-64"
                      onOpen={() => setPermissionsRole(role)}
                    />
                  )}
                </TableCell>
                <TableCell>
                  <StatusBadge status={role.status} />
                </TableCell>
                <TableCell fixedRight>
                  <div className="flex items-center justify-center gap-1">
                    {renderTransitionActions(role)}
                    <Permission resource="button.admin.roles.update">
                      <TableRowAction
                        icon={<Pencil />}
                        label="编辑"
                        tooltip="编辑"
                        onClick={() => onEdit(role)}
                      />
                    </Permission>
                    {(!role.builtIn || canDeleteBuiltIn) && (
                      <Permission resource="button.admin.roles.delete">
                        <TableRowAction
                          icon={<Trash2 />}
                          label="删除"
                          tooltip="删除"
                          className="text-destructive hover:text-destructive"
                          onClick={() => onDelete(role)}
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
        open={permissionsRole !== null}
        onOpenChange={(open) => {
          if (!open) setPermissionsRole(null);
        }}
        title="角色权限"
        description={
          permissionsRole
            ? `${permissionsRole.name}（${permissionsRole.id}）绑定的权限`
            : ""
        }
        items={(permissionsRole?.permissionIds ?? []).map((permissionId) => ({
          id: permissionId,
          name: permissionName(permissionId),
        }))}
        emptyText="该角色未绑定权限。"
      />
    </>
  );
}
