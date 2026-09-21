"use client";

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
import type { DataPermissionPolicy } from "@workspace/domains-auth/domain";
import { DATA_PERMISSION_SCOPE_TYPE_LABELS } from "@workspace/domains-auth/domain";
import { Permission } from "@/components/permission";

interface Props {
  records: DataPermissionPolicy[];
  loading: boolean;
  roleName: (id: string) => string;
  resourceName: (id: string) => string;
  onEdit: (policy: DataPermissionPolicy) => void;
  onDelete: (policy: DataPermissionPolicy) => void;
}

export function DataPermissionPoliciesTable({
  records,
  loading,
  roleName,
  resourceName,
  onEdit,
  onDelete,
}: Props) {
  return (
    <Table containerClassName="h-full" className={records.length === 0 ? "h-full" : undefined}>
      <TableHeader>
        <TableRow>
          <TableHead>策略编码</TableHead>
          <TableHead>角色</TableHead>
          <TableHead>资源</TableHead>
          <TableHead>策略类型</TableHead>
          <TableHead>范围值</TableHead>
          <TableHead className="text-center" fixedRight>操作</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <DataTableState
          loading={loading}
          isEmpty={records.length === 0}
          colSpan={6}
          emptyTitle="暂无数据"
          emptyDescription="当前没有可展示的数据权限策略，试试新建一条。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((policy) => (
            <TableRow key={policy.id}>
              <TableCell className="font-mono text-[0.8125rem]">{policy.id}</TableCell>
              <TableCell>{roleName(policy.roleId)}</TableCell>
              <TableCell>{resourceName(policy.resourceId)}</TableCell>
              <TableCell>
                <Badge variant="secondary">{DATA_PERMISSION_SCOPE_TYPE_LABELS[policy.scopeType]}</Badge>
              </TableCell>
              <TableCell className="max-w-72 truncate">
                {(policy.scopeValues ?? []).length > 0 ? (policy.scopeValues ?? []).join(", ") : "-"}
              </TableCell>
              <TableCell fixedRight>
                <div className="flex items-center justify-center gap-1">
                  <Permission resource="button.admin.data-permission-policies.update">
                    <TableRowAction
                      icon={<Pencil />}
                      label="编辑"
                      tooltip="编辑"
                      onClick={() => onEdit(policy)}
                    />
                  </Permission>
                  <Permission resource="button.admin.data-permission-policies.delete">
                    <TableRowAction
                      icon={<Trash2 />}
                      label="删除"
                      tooltip="删除"
                      className="text-destructive hover:text-destructive"
                      onClick={() => onDelete(policy)}
                    />
                  </Permission>
                </div>
              </TableCell>
            </TableRow>
          ))}
        </DataTableState>
      </TableBody>
    </Table>
  );
}
