import { DataTableColumn } from "@workspace/ui/components/data-table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { Badge } from "@workspace/ui/components/badge";
import { Pencil, Trash2 } from "lucide-react";
import { getColorInlineStyle } from "@workspace/ui/lib/color-utils";

export interface Tag {
  id: string;
  name: string;
  slug: string;
  categoryId: string;
  categoryName: string;
  color: string;
}

export const tagColumns: DataTableColumn<Tag>[] = [
  { key: "name", header: "名称", width: "w-40" },
  { key: "slug", header: "Slug", width: "w-30" },
  {
    key: "categoryName",
    header: "类别",
    width: "w-30",
    render: (item) => <Badge variant="outline">{item.categoryName}</Badge>,
  },
  {
    key: "color",
    header: "颜色",
    width: "w-24",
    render: (item) => {
      const style = getColorInlineStyle(item.color);
      return (
        <Badge
          variant="outline"
          style={{
            backgroundColor: style.backgroundColor,
            color: style.color,
            borderColor: style.borderColor,
          }}
        >
          {item.name}
        </Badge>
      );
    },
  },
];

export function createTagRowActions(
  onEdit: (tag: Tag) => void,
  onDelete: (tag: Tag) => void,
) {
  // eslint-disable-next-line react/display-name
  return (item: Tag) => (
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
