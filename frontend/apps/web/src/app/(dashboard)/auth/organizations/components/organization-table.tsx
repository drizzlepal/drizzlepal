"use client";

import { Inbox, Pencil, Power, Trash2 } from "lucide-react";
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
import type { Organization } from "@workspace/domains-auth/domain";
import { ORGANIZATION_STATUS_LABELS } from "@workspace/domains-auth/domain";
import { Permission } from "@/components/permission";

type OrganizationTransition = "activate" | "deactivate";

interface OrganizationTableProps {
  records: Organization[];
  loading: boolean;
  parentName: (id?: string | null) => string;
  onEdit: (organization: Organization) => void;
  onDelete: (organization: Organization) => void;
  onTransition?: (organization: Organization, action: OrganizationTransition) => void;
}

export function OrganizationTable({
  records,
  loading,
  parentName,
  onEdit,
  onDelete,
  onTransition,
}: OrganizationTableProps) {
  const renderTransitionActions = (organization: Organization) => {
    if (!onTransition) return null;
    if (organization.status === "ACTIVE") {
      return (
        <TableRowAction
          icon={<Power />}
          label="停用"
          tooltip="停用"
          onClick={() => onTransition(organization, "deactivate")}
        />
      );
    }
    if (organization.status === "INACTIVE") {
      return (
        <TableRowAction
          icon={<Power />}
          label="启用"
          tooltip="启用"
          onClick={() => onTransition(organization, "activate")}
        />
      );
    }
    return null;
  };
  return (
    <Table containerClassName="h-full" className={records.length === 0 ? "h-full" : undefined}>
      <TableHeader>
        <TableRow>
          <TableHead>组织编码</TableHead>
          <TableHead>组织名称</TableHead>
          <TableHead>上级组织</TableHead>
          <TableHead>排序</TableHead>
          <TableHead>状态</TableHead>
          <TableHead className="text-center" fixedRight>操作</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <DataTableState
          loading={loading}
          isEmpty={records.length === 0}
          colSpan={6}
          emptyTitle="暂无数据"
          emptyDescription="当前没有可展示的组织，试试调整筛选条件或新建。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((organization) => (
            <TableRow key={organization.id}>
              <TableCell className="font-mono text-[0.8125rem]">{organization.id}</TableCell>
              <TableCell className="font-medium">{organization.name}</TableCell>
              <TableCell>{parentName(organization.parentId)}</TableCell>
              <TableCell>{organization.sort}</TableCell>
              <TableCell>
                <Badge variant={organization.status === "ACTIVE" ? "default" : "secondary"}>
                  {ORGANIZATION_STATUS_LABELS[organization.status]}
                </Badge>
              </TableCell>
              <TableCell fixedRight>
                <div className="flex items-center justify-center gap-1">
                  {renderTransitionActions(organization)}
                  <Permission resource="button.admin.organizations.update">
                    <TableRowAction
                      icon={<Pencil />}
                      label="编辑"
                      tooltip="编辑"
                      onClick={() => onEdit(organization)}
                    />
                  </Permission>
                  <Permission resource="button.admin.organizations.delete">
                    <TableRowAction
                      icon={<Trash2 />}
                      label="删除"
                      tooltip="删除"
                      className="text-destructive hover:text-destructive"
                      onClick={() => onDelete(organization)}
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
