"use client";

import { DataTableColumn } from "@workspace/ui/components/data-table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { Badge } from "@workspace/ui/components/badge";
import { cn } from "@workspace/ui/lib/utils";
import { Trash2, Download, FileIcon, Image, Video, Music, FileText } from "lucide-react";
import type { File, FileType } from "@/lib/file-api";
import { formatFileSize, getFileTypeLabel, getFileTypeColor } from "@/lib/file-api";

function formatDateTime(date: Date): string {
  return new Date(date).toLocaleString("zh-CN", {
    year: "numeric",
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function getFileIcon(type: FileType) {
  switch (type) {
    case "image":
      return <Image className="size-4" />;
    case "video":
      return <Video className="size-4" />;
    case "audio":
      return <Music className="size-4" />;
    case "document":
      return <FileText className="size-4" />;
    default:
      return <FileIcon className="size-4" />;
  }
}

export function createFileColumns(): DataTableColumn<File>[] {
  return [
    {
      key: "originalName",
      header: "文件名",
      width: "w-64",
      render: (item) => (
        <div className="flex items-center gap-2">
          <span style={{ color: getFileTypeColor(item.fileType) }}>
            {getFileIcon(item.fileType)}
          </span>
          <span className="truncate">{item.originalName}</span>
        </div>
      ),
    },
    {
      key: "fileType",
      header: "类型",
      width: "w-24",
      render: (item) => (
        <Badge
          variant="outline"
          className={cn("border-2")}
          style={{
            borderColor: getFileTypeColor(item.fileType),
            color: getFileTypeColor(item.fileType),
            backgroundColor: `${getFileTypeColor(item.fileType)}10`,
          }}
        >
          {getFileTypeLabel(item.fileType)}
        </Badge>
      ),
    },
    {
      key: "fileSize",
      header: "大小",
      width: "w-24",
      render: (item) => formatFileSize(item.fileSize),
    },
    {
      key: "createdAt",
      header: "上传时间",
      width: "w-36",
      render: (item) => formatDateTime(item.createdAt),
    },
  ];
}

export function createFileRowActions(
  onDelete: (file: File) => void,
  onDownload: (file: File) => void,
) {
  const FileRowActions = (item: File) => (
    <div className="flex items-center gap-1">
      <TableRowAction
        icon={<Download className="size-3" />}
        label="下载"
        tooltip="下载"
        onClick={() => onDownload(item)}
      />
      <TableRowAction
        icon={<Trash2 className="size-3" />}
        label="删除"
        tooltip="删除"
        onClick={() => onDelete(item)}
      />
    </div>
  );

  FileRowActions.displayName = "FileRowActions";

  return FileRowActions;
}
