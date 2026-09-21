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
import { Tag } from "@workspace/business-ui/components/tag";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import { Permission, useHasResource } from "@/components/permission";
import type { Tag as TagModel } from "@workspace/domains-tag/domain";

interface TagsTableProps {
  records: TagModel[];
  loading: boolean;
  categoryName: (id?: string | null) => string;
  onEdit: (tag: TagModel) => void;
  onDelete: (tag: TagModel) => void;
}

export function TagsTable({
  records,
  loading,
  categoryName,
  onEdit,
  onDelete,
}: TagsTableProps) {
  const canDeleteBuiltIn = useHasResource("button.admin.builtin.delete");
  return (
    <Table
      containerClassName="h-full"
      className={records.length === 0 ? "h-full" : undefined}
    >
      <TableHeader>
        <TableRow>
          <TableHead>标签名称</TableHead>
          <TableHead>所属分类</TableHead>
          <TableHead>描述</TableHead>
          <TableHead>预览</TableHead>
          <TableHead className="text-center" fixedRight>操作</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <DataTableState
          loading={loading}
          isEmpty={records.length === 0}
          colSpan={5}
          emptyTitle="暂无标签"
          emptyDescription="当前筛选下没有可展示的标签，试试切换分类或新建。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((tag) => (
            <TableRow key={tag.id}>
              <TableCell className="font-medium">
                <span className="inline-flex items-center gap-2">
                  {tag.name}
                  {tag.builtIn && (
                    <span className="rounded-full border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground">
                      内置
                    </span>
                  )}
                </span>
              </TableCell>
              <TableCell>{categoryName(tag.categoryId)}</TableCell>
              <TableCell className="max-w-192 truncate text-muted-foreground">
                {tag.description || "-"}
              </TableCell>
              <TableCell>
                <Tag
                  name={tag.name}
                  color={tag.color}
                  description={tag.description}
                />
              </TableCell>
              <TableCell fixedRight>
                <div className="flex items-center justify-center gap-1">
                  <Permission resource="button.admin.tags.update">
                    <TableRowAction
                      icon={<Pencil />}
                      label="编辑"
                      tooltip="编辑"
                      onClick={() => onEdit(tag)}
                    />
                  </Permission>
                  {(!tag.builtIn || canDeleteBuiltIn) && (
                    <Permission resource="button.admin.tags.delete">
                      <TableRowAction
                        icon={<Trash2 />}
                        label="删除"
                        tooltip="删除"
                        className="text-destructive hover:text-destructive"
                        onClick={() => onDelete(tag)}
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
