"use client";

import * as React from "react";
import { Archive, ArchiveRestore, RefreshCw, Trash2 } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { Button } from "@workspace/ui/components/button";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import {
  fetchAllContentAttachments,
  archiveContentAttachment,
  purgeContentAttachment,
  purgeArchivedContentAttachments,
  restoreContentAttachment,
} from "@/lib/content-api";
import type { ContentAttachment } from "@workspace/domains-content/domain";
import { formatDateTime } from "@workspace/commons/utils/date";

function formatBytes(bytes: number): string {
  if (bytes === 0) return "0 B";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + " " + sizes[i];
}

interface ContentAttachmentsClientProps {}

export function ContentAttachmentsClient(_props: ContentAttachmentsClientProps) {
  const [attachments, setAttachments] = React.useState<ContentAttachment[]>([]);
  const [activeTab, setActiveTab] = React.useState<"all" | "archived">("all");
  const [purging, setPurging] = React.useState(false);

  const load = React.useCallback(async () => {
    const data = await fetchAllContentAttachments();
    setAttachments(data);
  }, []);

  React.useEffect(() => {
    load();
  }, [load]);

  const archived = attachments.filter((a) => Boolean(a.archived));
  const active = attachments.filter((a) => !Boolean(a.archived));

  const handleArchive = async (attachment: ContentAttachment) => {
    await archiveContentAttachment(attachment.contentId, attachment.id);
    toast.success(`已归档附件：${attachment.fileName}`);
    await load();
  };

  const handleRestore = async (attachment: ContentAttachment) => {
    await restoreContentAttachment(attachment.contentId, attachment.id);
    toast.success(`已恢复附件：${attachment.fileName}`);
    await load();
  };

  const handlePurge = async (attachment: ContentAttachment) => {
    await purgeContentAttachment(attachment.contentId, attachment.id);
    toast.success(`已彻底删除附件：${attachment.fileName}`);
    await load();
  };

  const handlePurgeArchived = async () => {
    setPurging(true);
    try {
      const res = await purgeArchivedContentAttachments();
      toast.success(`归档清理完成：本次彻底删除 ${res.count ?? 0} 个附件`);
      await load();
    } catch (error) {
      toast.error("归档清理失败");
    } finally {
      setPurging(false);
    }
  };

  const rows = activeTab === "archived" ? archived : active;

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center gap-2">
        <Tabs defaultValue="all" onValueChange={(v) => setActiveTab(v as "all" | "archived")}>
          <TabsList className="flex-[1] max-w-[320px]">
            <TabsTrigger value="all">全部附件</TabsTrigger>
            <TabsTrigger value="archived">归档附件</TabsTrigger>
          </TabsList>
        </Tabs>
        {activeTab === "archived" && (
          <Button
            size="sm"
            onClick={handlePurgeArchived}
            disabled={purging}
            className="ml-auto"
          >
            {purging ? (
              <>
                <RefreshCw className="size-4 mr-2 animate-spin" />
                清理中…
              </>
            ) : (
              <>
                <RefreshCw className="size-4 mr-2" />
                立即执行归档清理
              </>
            )}
          </Button>
        )}
      </div>

      <Table>
        <TableHeader>
          <TableRow>
            <TableHead className="w-[220px]">附件文件名</TableHead>
            <TableHead>关联内容标题</TableHead>
            <TableHead className="w-[120px]">内容 ID</TableHead>
            <TableHead className="w-[100px]">类型</TableHead>
            <TableHead className="w-[100px]">大小</TableHead>
            <TableHead className="w-[160px]">上传时间</TableHead>
            <TableHead className="w-[100px]">状态</TableHead>
            <TableHead className="w-[140px]">操作</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {rows.map((attachment) => {
            const isArchived = Boolean(attachment.archived);
            return (
              <TableRow key={attachment.id}>
                <TableCell>{attachment.fileName}</TableCell>
                <TableCell>{attachment.contentId}</TableCell>
                <TableCell className="text-sm text-muted-foreground">{attachment.kind}</TableCell>
                <TableCell className="text-sm text-muted-foreground">{formatBytes(attachment.sizeBytes)}</TableCell>
                <TableCell className="text-sm text-muted-foreground">
                  {formatDateTime(new Date(attachment.createdAt))}
                </TableCell>
                <TableCell>
                  {isArchived ? (
                    <span className="inline-flex items-center gap-1 rounded-full border border-amber-200 bg-amber-50 px-2 py-0.5 text-xs text-amber-800">
                      <Archive className="size-3" /> 已归档
                    </span>
                  ) : (
                    <span className="inline-flex items-center gap-1 rounded-full border border-green-200 bg-green-50 px-2 py-0.5 text-xs text-green-800">
                      正常
                    </span>
                  )}
                </TableCell>
                <TableCell>
                  <div className="flex gap-1">
                    {!isArchived && (
                      <TableRowAction
                        icon={<Archive />}
                        label="归档"
                        tooltip="归档附件（30 天后彻底删除）"
                        onClick={() => handleArchive(attachment)}
                      />
                    )}
                    {isArchived && (
                      <TableRowAction
                        icon={<ArchiveRestore />}
                        label="恢复"
                        tooltip="恢复归档附件"
                        onClick={() => handleRestore(attachment)}
                      />
                    )}
                    <TableRowAction
                      icon={<Trash2 />}
                      label={isArchived ? "彻底删除" : "归档删除"}
                      tooltip={isArchived ? "立即彻底删除附件" : "归档附件（30 天后彻底删除）"}
                      onClick={() => (isArchived ? handlePurge(attachment) : handleArchive(attachment))}
                      className="text-destructive"
                    />
                  </div>
                </TableCell>
              </TableRow>
            );
          })}
          {rows.length === 0 && (
            <TableRow>
              <TableCell colSpan={8} className="text-center text-muted-foreground py-4">
                {activeTab === "archived" ? "暂无归档附件" : "暂无附件"}
              </TableCell>
            </TableRow>
          )}
        </TableBody>
      </Table>
    </div>
  );
}
