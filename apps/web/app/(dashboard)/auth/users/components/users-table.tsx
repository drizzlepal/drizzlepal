import { Inbox, Lock, LockOpen, Pencil, Power, Trash2 } from "lucide-react";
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
import type { AdminUser } from "@workspace/domains-auth/domain";
import { Permission, useHasResource } from "@/components/permission";

type UserTransition = "activate" | "deactivate" | "lock" | "unlock";

interface UsersTableProps {
  records: AdminUser[];
  loading: boolean;
  roleName: (id: string) => string;
  onEdit: (user: AdminUser) => void;
  onDelete: (user: AdminUser) => void;
  onTransition?: (user: AdminUser, action: UserTransition) => void;
}

export function UsersTable({
  records,
  loading,
  roleName,
  onEdit,
  onDelete,
  onTransition,
}: UsersTableProps) {
  const canDeleteBuiltIn = useHasResource("button.admin.builtin.delete");
  const renderTransitionActions = (user: AdminUser) => {
    if (!onTransition) return null;
    if (user.status === "ACTIVE") {
      return (
        <>
          <Permission resource="button.admin.users.deactivate">
            <TableRowAction
              icon={<Power />}
              label="停用"
              tooltip="停用"
              onClick={() => onTransition(user, "deactivate")}
            />
          </Permission>
          <Permission resource="button.admin.users.lock">
            <TableRowAction
              icon={<Lock />}
              label="锁定"
              tooltip="锁定"
              onClick={() => onTransition(user, "lock")}
            />
          </Permission>
        </>
      );
    }
    if (user.status === "INACTIVE") {
      return (
        <Permission resource="button.admin.users.activate">
          <TableRowAction
            icon={<Power />}
            label="启用"
            tooltip="启用"
            onClick={() => onTransition(user, "activate")}
          />
        </Permission>
      );
    }
    if (user.status === "LOCKED") {
      return (
        <>
          <Permission resource="button.admin.users.unlock">
            <TableRowAction
              icon={<LockOpen />}
              label="解锁"
              tooltip="解锁"
              onClick={() => onTransition(user, "unlock")}
            />
          </Permission>
          <Permission resource="button.admin.users.deactivate">
            <TableRowAction
              icon={<Power />}
              label="停用"
              tooltip="停用"
              onClick={() => onTransition(user, "deactivate")}
            />
          </Permission>
        </>
      );
    }
    return null;
  };
  return (
    <Table
      containerClassName="h-full"
      className={records.length === 0 ? "h-full" : undefined}
    >
      <TableHeader>
        <TableRow>
          <TableHead>用户编码</TableHead>
          <TableHead>用户名</TableHead>
          <TableHead>邮箱</TableHead>
          <TableHead>手机号</TableHead>
          <TableHead>角色</TableHead>
          <TableHead>状态</TableHead>
          <TableHead className="text-center" fixedRight>操作</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <DataTableState
          loading={loading}
          isEmpty={records.length === 0}
          colSpan={7}
          emptyTitle="暂无数据"
          emptyDescription="当前没有可展示的用户，试试调整筛选条件或新建。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((user) => (
            <TableRow key={user.id}>
              <TableCell className="font-mono text-[0.8125rem]">
                {user.id}
              </TableCell>
              <TableCell className="font-medium">
                <span className="inline-flex items-center gap-2">
                  {user.username}
                  {user.builtIn && (
                    <span className="rounded-full border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground">
                      内置
                    </span>
                  )}
                </span>
              </TableCell>
              <TableCell>{user.email || "-"}</TableCell>
              <TableCell>{user.mobile || "-"}</TableCell>
              <TableCell>
                <div className="flex max-w-64 flex-wrap gap-1">
                  {(user.roleIds ?? []).length === 0 ? (
                    <span className="text-muted-foreground">-</span>
                  ) : (
                    user.roleIds.map((roleId) => (
                      <span
                        key={roleId}
                        className="rounded-full border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground"
                      >
                        {roleName(roleId)}
                      </span>
                    ))
                  )}
                </div>
              </TableCell>
              <TableCell>
                <StatusBadge status={user.status} />
              </TableCell>
              <TableCell fixedRight>
                <div className="flex items-center justify-center gap-1">
                  {renderTransitionActions(user)}
                  <Permission resource="button.admin.users.update">
                    <TableRowAction
                      icon={<Pencil />}
                      label="编辑"
                      tooltip="编辑"
                      onClick={() => onEdit(user)}
                    />
                  </Permission>
                  {(!user.builtIn || canDeleteBuiltIn) && (
                    <Permission resource="button.admin.users.delete">
                      <TableRowAction
                        icon={<Trash2 />}
                        label="删除"
                        tooltip="删除"
                        className="text-destructive hover:text-destructive"
                        onClick={() => onDelete(user)}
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
