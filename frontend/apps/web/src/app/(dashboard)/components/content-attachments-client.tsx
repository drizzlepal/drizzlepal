"use client";

import * as React from "react";
import { useRouter } from "next/navigation";
import {
  Archive,
  ArchiveRestore,
  Link2,
  RefreshCw,
  Search,
  SortAsc,
  SortDesc,
  Trash2,
} from "lucide-react";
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
  fetchContentById,
  archiveContentAttachment,
  purgeContentAttachment,
  purgeArchivedContentAttachments,
  restoreContentAttachment,
} from "@/lib/client/apis/content-api";
import type { ContentAttachment } from "@workspace/domains-content/domain";
import type {
  AttachmentPageResponse,
  AttachmentQuery,
} from "@workspace/domains-content/application";
import { formatDateTime } from "@workspace/commons/utils/date";
import { Permission } from "@/components/permission";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import { MarkdownArticleView } from "@workspace/business-ui/components/markdown-article-view";
import { Pagination } from "@workspace/ui/components/pagination";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";

const ATTACHMENT_KINDS = ["IMAGE", "VIDEO", "DOC", "AUDIO", "OTHER"] as const;

function formatBytes(bytes: number): string {
  if (bytes === 0) return "0 B";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + " " + sizes[i];
}

interface ContentAttachmentsClientProps {}

export function ContentAttachmentsClient(_props: ContentAttachmentsClientProps) {
  const router = useRouter();
  const [page, setPage] = React.useState(1);
  const [size, setSize] = React.useState(20);
  const [keyword, setKeyword] = React.useState("");
  const [kind, setKind] = React.useState<string | undefined>(undefined);
  const [archivedFilter, setArchivedFilter] = React.useState<boolean | undefined>(undefined);
  const [sortBy, setSortBy] = React.useState<"sizeBytes" | "createdAt" | undefined>("createdAt");
  const [asc, setAsc] = React.useState(false);

  const [activeTab, setActiveTab] = React.useState<"all" | "archived">("all");
  const [attachments, setAttachments] = React.useState<ContentAttachment[]>([]);
  const [total, setTotal] = React.useState(0);
  const [loading, setLoading] = React.useState(false);
  const [purging, setPurging] = React.useState(false);

  // 内容详情弹窗
  const [viewingContent, setViewingContent] = React.useState<{
    id: string;
    title: string;
    summary: string;
    body: string;
    status: string;
    type: string;
    visibility: string;
    createdAt: string;
  } | null>(null);

  const load = React.useCallback(async () => {
    setLoading(true);
    try {
      const query: AttachmentQuery = {
        page,
        size,
        keyword: keyword || undefined,
        kind: kind || undefined,
        archived: archivedFilter,
        sortBy,
        asc,
      };
      const data: AttachmentPageResponse = await fetchAllContentAttachments(query);
      setAttachments(data.records);
      setTotal(data.total);
    } catch (error) {
      toast.error("加载附件列表失败");
    } finally {
      setLoading(false);
    }
  }, [page, size, keyword, kind, archivedFilter, sortBy, asc]);

  React.useEffect(() => {
    load();
  }, [load]);

  const rows = activeTab === "archived"
    ? attachments.filter((a) => Boolean(a.archived))
    : attachments.filter((a) => !Boolean(a.archived));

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

  const handleViewContent = async (contentId: string) => {
    try {
      const content = await fetchContentById(contentId);
      setViewingContent({
        id: content.id,
        title: content.title,
        summary: content.summary ?? "",
        body: content.body ?? "",
        status: content.status,
        type: content.type,
        visibility: content.visibility,
        createdAt: content.createdAt,
      });
    } catch (error) {
      toast.error("加载内容详情失败");
    }
  };

  const handleCloseView = () => {
    setViewingContent(null);
  };

  const sortedRows = [...rows].sort((a, b) => {
    if (sortBy === "sizeBytes") {
      return asc ? a.sizeBytes - b.sizeBytes : b.sizeBytes - a.sizeBytes;
    }
    const ta = new Date(a.createdAt).getTime();
    const tb = new Date(b.createdAt).getTime();
    return asc ? ta - tb : tb - ta;
  });

  const kindLabel: Record<string, string> = {
    IMAGE: "图片",
    VIDEO: "视频",
    DOC: "文档",
    AUDIO: "音频",
    OTHER: "其他",
  };

  return (
    <div className="flex-1 min-h-0 flex flex-col gap-4">
      {/* 搜索与筛选栏 */}
      <div className="flex flex-col sm:flex-row sm:items-center gap-3">
        <div className="flex-[1] min-w-[240px]">
          <Input
            placeholder="搜索文件名或内容标题"
            value={keyword}
            onChange={(e) => {
              setKeyword(e.target.value);
              setPage(1);
            }}
            startIcon={<Search className="size-4" />}
          />
        </div>
        <Select
          defaultValue="all"
          onValueChange={(v) => {
            setKind(v === "all" ? undefined : v);
            setPage(1);
          }}
        >
          <SelectTrigger className="w-[140px]">
            <SelectValue placeholder="全部类型" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="all">全部类型</SelectItem>
            {ATTACHMENT_KINDS.map((item) => (
              <SelectItem key={item} value={item}>
                {kindLabel[item]}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Select
          defaultValue="all"
          onValueChange={(v) => {
            setArchivedFilter(
              v === "archived" ? true : v === "active" ? false : undefined,
            );
            setPage(1);
          }}
        >
          <SelectTrigger className="w-[140px]">
            <SelectValue placeholder="全部状态" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="all">全部状态</SelectItem>
            <SelectItem value="active">正常</SelectItem>
            <SelectItem value="archived">已归档</SelectItem>
          </SelectContent>
        </Select>
        <Select
          defaultValue="createdAt"
          onValueChange={(v) => {
            setSortBy(v === "size" ? "sizeBytes" : "createdAt");
          }}
        >
          <SelectTrigger className="w-[140px]">
            <SelectValue placeholder="按上传时间排序" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="createdAt">上传时间</SelectItem>
            <SelectItem value="size">文件大小</SelectItem>
          </SelectContent>
        </Select>
        <Button
          onClick={() => setAsc(!asc)}
          size="sm"
          variant="outline"
          className="h-9"
        >
          {asc ? <SortAsc className="size-4" /> : <SortDesc className="size-4" />}
          {asc ? "升序" : "降序"}
        </Button>
      </div>

      {/* 归档 Tab */}
      <div className="flex items-center gap-2">
        <Tabs defaultValue="all" onValueChange={(v) => setActiveTab(v as "all" | "archived")}>
          <TabsList className="flex-[1] max-w-[320px]">
            <TabsTrigger value="all">全部附件</TabsTrigger>
            <TabsTrigger value="archived">归档附件</TabsTrigger>
          </TabsList>
        </Tabs>
        {activeTab === "archived" && (
          <Permission resource="api.contents.attachment.manage">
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
          </Permission>
        )}
      </div>

      {/* 分页固定在表格上方 */}
      <Pagination
        className="shrink-0"
        total={total}
        page={page}
        pageSize={size}
        onPageChange={(nextPage) => setPage(nextPage)}
        onPageSizeChange={(nextSize) => {
          setSize(nextSize);
          setPage(1);
        }}
      />

      {/* 附件表格（可滚动区域） */}
      <div className="flex-1 min-h-0 overflow-y-auto">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead className="w-[260px]">附件文件名</TableHead>
              <TableHead>关联内容标题</TableHead>
              <TableHead className="w-[140px]">内容 ID</TableHead>
              <TableHead className="w-[100px]">类型</TableHead>
              <TableHead className="w-[100px]">大小</TableHead>
              <TableHead className="w-[160px]">上传时间</TableHead>
              <TableHead className="w-[100px]">状态</TableHead>
              <TableHead className="w-[140px]">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {sortedRows.map((attachment) => {
              const isArchived = Boolean(attachment.archived);
              return (
                <TableRow key={attachment.id}>
                  <TableCell>
                    {attachment.fileName}
                  </TableCell>
                  <TableCell className="max-w-[200px] truncate">
                    {attachment.contentTitle ? (
                      <Button
                        variant="link"
                        size="sm"
                        onClick={() => handleViewContent(attachment.contentId)}
                        className="text-primary underline-offset-4 hover:underline font-medium truncate max-w-[180px] block"
                      >
                        {attachment.contentTitle}
                      </Button>
                    ) : (
                      <span className="text-muted-foreground text-sm">无标题内容</span>
                    )}
                  </TableCell>
                  <TableCell className="text-xs text-muted-foreground truncate">
                    {attachment.contentId}
                  </TableCell>
                  <TableCell className="text-sm text-muted-foreground">
                    {kindLabel[attachment.kind as keyof typeof kindLabel] ?? attachment.kind}
                  </TableCell>
                  <TableCell className="text-sm text-muted-foreground">
                    {formatBytes(attachment.sizeBytes)}
                  </TableCell>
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
                        <Permission resource="api.contents.attachment.manage">
                          <TableRowAction
                            icon={<Archive />}
                            label="归档"
                            tooltip="归档附件（30 天后彻底删除）"
                            onClick={() => handleArchive(attachment)}
                          />
                        </Permission>
                      )}
                      {isArchived && (
                        <Permission resource="api.contents.attachment.manage">
                          <TableRowAction
                            icon={<ArchiveRestore />}
                            label="恢复"
                            tooltip="恢复归档附件"
                            onClick={() => handleRestore(attachment)}
                          />
                        </Permission>
                      )}
                      <Permission resource="api.contents.attachment.manage">
                        <TableRowAction
                          icon={<Trash2 />}
                          label={isArchived ? "彻底删除" : "归档删除"}
                          tooltip={isArchived ? "立即彻底删除附件" : "归档附件（30 天后彻底删除）"}
                          onClick={() => (isArchived ? handlePurge(attachment) : handleArchive(attachment))}
                          className="text-destructive"
                        />
                      </Permission>
                    </div>
                  </TableCell>
                </TableRow>
              );
            })}
            {sortedRows.length === 0 && (
              <TableRow>
                <TableCell colSpan={8} className="text-center text-muted-foreground py-4">
                  {activeTab === "archived" ? "暂无归档附件" : "暂无附件"}
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </div>

      {/* 内容详情弹窗 */}
      <Dialog open={viewingContent !== null} onOpenChange={handleCloseView}>
        <DialogContent
          className="w-[50vw] max-w-[50vw]"
          style={{ width: '50vw', maxWidth: '50vw' }}
        >
          <DialogHeader>
            <DialogTitle>内容详情：{viewingContent?.title}</DialogTitle>
            <DialogDescription asChild>
              <div className="flex flex-col gap-2">
                <div className="flex items-center gap-2 text-xs text-muted-foreground">
                  <span className="font-medium">内容 ID：</span>
                  <span className="truncate max-w-[300px]">{viewingContent?.id}</span>
                </div>
                <div className="flex items-center gap-2 text-xs text-muted-foreground">
                  <span className="font-medium">类型：</span>
                  <span>{viewingContent?.type}</span>
                </div>
                <div className="flex items-center gap-2 text-xs text-muted-foreground">
                  <span className="font-medium">状态：</span>
                  <span>{viewingContent?.status}</span>
                </div>
                <div className="flex items-center gap-2 text-xs text-muted-foreground">
                  <span className="font-medium">可见性：</span>
                  <span>{viewingContent?.visibility}</span>
                </div>
                <div className="flex items-center gap-2 text-xs text-muted-foreground">
                  <span className="font-medium">创建时间：</span>
                  <span>{formatDateTime(new Date(viewingContent?.createdAt ?? ""))}</span>
                </div>
              </div>
            </DialogDescription>
          </DialogHeader>
          {viewingContent?.summary && (
            <div className="py-2 text-sm text-muted-foreground">{viewingContent.summary}</div>
          )}
          {viewingContent?.body && (
            <div className="max-h-[30rem] overflow-y-auto py-4">
              <MarkdownArticleView value={viewingContent.body} />
            </div>
          )}
          <DialogFooter>
            <Button variant="outline" onClick={handleCloseView}>
              关闭
            </Button>
            <Button onClick={() => viewingContent?.id && window.open(`/article/${viewingContent.id}`, '_blank')}>
              打开详情页 <Link2 className="ml-1 size-4" />
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
