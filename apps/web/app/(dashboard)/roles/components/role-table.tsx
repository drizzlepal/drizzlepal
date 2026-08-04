import { DataTableColumn } from "@workspace/ui/components/data-table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { Badge } from "@workspace/ui/components/badge";
import { Pencil, Trash2 } from "lucide-react";
import type { Role } from "@/lib/models";

export const roleColumns: DataTableColumn<Role>[] = [
  { key: "name", header: "角色名称", width: "w-32" },
  { key: "description", header: "描述" },
  {
    key: "permissionIds",
    header: "权限数量",
    width: "w-24",
    render: (item) => (
      <Badge variant="outline">{item.permissionIds?.length || 0} 个权限</Badge>
    ),
  },
  { key: "createdAt", header: "创建时间", width: "w-40" },
];

export function createRoleRowActions(
  onEdit: (role: Role) => void,
  onDelete: (role: Role) => void,
) {
  // eslint-disable-next-line react/display-name
  return (item: Role) => (
    <div className="flex items-center gap-1">
      <TableRowAction
        icon={<Pencil className="size-3" />}
        label="编辑"
        tooltip="编辑"
        onClick={() => onEdit(item)}
      />
      <TableRowAction
        icon={<Trash2 className="size-3" />}
        label="删除"
        tooltip="删除"
        onClick={() => onDelete(item)}
      />
    </div>
  );
}
