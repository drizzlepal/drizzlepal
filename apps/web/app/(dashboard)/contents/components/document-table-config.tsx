import { DataTableColumn } from "@workspace/ui/components/data-table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { Badge } from "@workspace/ui/components/badge";
import { cn } from "@workspace/ui/lib/utils";
import { Pencil, Trash2, Send } from "lucide-react";
import type { Document } from "@/lib/document-api";

export type { Document };

export const statusStyles: Record<Document["status"], string> = {
  draft: "bg-gray-500/10 text-gray-700 dark:text-gray-400 border-gray-500/20",
  published: "bg-green-500/10 text-green-700 dark:text-green-400 border-green-500/20",
  archived: "bg-yellow-500/10 text-yellow-700 dark:text-yellow-400 border-yellow-500/20",
};

export const typeStyles: Record<Document["type"], string> = {
  markdown: "bg-blue-500/10 text-blue-700 dark:text-blue-400 border-blue-500/20",
  ppt: "bg-orange-500/10 text-orange-700 dark:text-orange-400 border-orange-500/20",
  office: "bg-purple-500/10 text-purple-700 dark:text-purple-400 border-purple-500/20",
};

function formatDate(date: Date): string {
  return date.toLocaleDateString("zh-CN", {
    year: "numeric",
    month: "short",
    day: "numeric",
  });
}

function formatDateTime(date: Date): string {
  return date.toLocaleString("zh-CN", {
    year: "numeric",
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

export function createDocumentColumns(): DataTableColumn<Document>[] {
  return [
    { key: "title", header: "标题", width: "w-64" },
    {
      key: "type",
      header: "类型",
      width: "w-24",
      render: (item) => (
        <Badge variant="outline" className={cn(typeStyles[item.type])}>
          {item.type === "markdown" && "Markdown"}
          {item.type === "ppt" && "PPT"}
          {item.type === "office" && "Office"}
        </Badge>
      ),
    },
    {
      key: "status",
      header: "状态",
      width: "w-24",
      render: (item) => (
        <Badge variant="outline" className={cn(statusStyles[item.status])}>
          {item.status === "draft" && "草稿"}
          {item.status === "published" && "已发布"}
          {item.status === "archived" && "已归档"}
        </Badge>
      ),
    },
    {
      key: "createdAt",
      header: "创建时间",
      width: "w-36",
      render: (item) => formatDateTime(new Date(item.createdAt)),
    },
    {
      key: "updatedAt",
      header: "更新时间",
      width: "w-36",
      render: (item) => formatDateTime(new Date(item.updatedAt)),
    },
  ];
}

export function createDocumentRowActions(
  onEdit: (document: Document) => void,
  onDelete: (document: Document) => void,
  onPublish: (document: Document) => void,
) {
  return (item: Document) => (
    <div className="flex items-center gap-1">
      {item.status === "draft" && (
        <TableRowAction
          icon={<Send className="size-3" />}
          label="发布"
          tooltip="发布"
          onClick={() => onPublish(item)}
        />
      )}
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
