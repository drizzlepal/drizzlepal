"use client";

import * as React from "react";
import { Archive, ArchiveRestore, ExternalLink, FileText, History, Link2, Loader2, Send, Trash2, Undo2, Upload } from "lucide-react";
import { useTheme } from "next-themes";
import { toast } from "@workspace/ui/lib/sonner";
import { Tag } from "@workspace/business-ui/components/tag";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Button } from "@workspace/ui/components/button";
import { useConfirm } from "@workspace/ui/components/confirm";
import { MarkdownArticleView } from "@workspace/business-ui/components/markdown-article-view";
import { HtmlPreview } from "@workspace/ui/components/html-preview";
import { AttachmentPreview } from "@workspace/ui/components/attachment-preview";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  fetchContentAttachments,
  fetchContentAttachmentUrl,
  deleteContentAttachment,
  uploadContentAttachment,
  publishContent,
  unpublishContent,
  archiveContent,
  unarchiveContent,
  restoreContentAttachment,
  purgeContentAttachment,
} from "@/lib/client/apis/content-api";
import type { Content, ContentAttachment } from "@workspace/domains-content/domain";
import { ContentBodyFormatBadge as BodyFormatBadge, ContentStatusBadge as StatusBadge, ContentTypeBadge as TypeBadge, ContentVisibilityBadge as VisibilityBadge } from "@workspace/business-ui/components/content-badges";
import { formatDateTime, parseDateTime } from "@workspace/commons/utils/date";
import { Permission } from "@/components/permission";

interface ContentDetailDialogProps {
  content: Content | null;
  onClose: () => void;
  onShare: (content: Content) => void;
  onShowRevisions: (content: Content) => void;
  onChanged?: () => void;
}

export function ContentDetailDialog({
  content,
  onClose,
  onShare,
  onShowRevisions,
  onChanged,
}: ContentDetailDialogProps) {
  const { resolvedTheme } = useTheme();
  const theme = resolvedTheme === "light" ? "light" : "dark";
  const { confirm, ConfirmDialog } = useConfirm();
  const [uploading, setUploading] = React.useState(false);
  const [deletingId, setDeletingId] = React.useState<string | null>(null);
  const [purgingId, setPurgingId] = React.useState<string | null>(null);
  const [loadingAttachments, setLoadingAttachments] = React.useState(false);
  const [attachments, setAttachments] = React.useState<ContentAttachment[]>([]);
  const fileInputRef = React.useRef<HTMLInputElement>(null);
  const canShare =
    content?.status === "PUBLISHED" && content?.visibility === "PUBLIC";
  const [transitioning, setTransitioning] = React.useState<
    "publish" | "unpublish" | "archive" | "unarchive" | null
  >(null);

  const handleTransition = async (
    action: "publish" | "unpublish" | "archive" | "unarchive",
  ) => {
    if (!content) return;
    const labels = {
      publish: "发布",
      unpublish: "取消发布",
      archive: "归档",
      unarchive: "恢复",
    } as const;
    const ok = await confirm({
      title: `${labels[action]}内容`,
      description: `确定要${labels[action]}内容「${content.title}」吗？`,
      confirmText: labels[action],
    });
    if (!ok) return;
    setTransitioning(action);
    try {
      const perform = {
        publish: publishContent,
        unpublish: unpublishContent,
        archive: archiveContent,
        unarchive: unarchiveContent,
      }[action];
      await perform(content.id);
      toast.success(`内容已${labels[action]}`);
      onChanged?.();
    } catch (error) {
      toast.error(`${labels[action]}失败`, {
        description: getErrorMessage(error, "请稍后重试"),
      });
    } finally {
      setTransitioning(null);
    }
  };

  const loadAttachments = React.useCallback(async () => {
    if (!content) {
      setAttachments([]);
      return;
    }

    setLoadingAttachments(true);
    try {
      const items = await fetchContentAttachments(content.id);
      // 详情弹窗展示所有附件（含已归档），归档态以视觉区分；
      // 已归档的附件仍可访问（正文里若仍引用 URL），故不隐藏。
      const resolved = await Promise.all(
        items.map(async (attachment) => {
          try {
            const withUrl = await fetchContentAttachmentUrl(content.id, attachment.id);
            return { ...attachment, url: withUrl.url };
          } catch {
            return attachment;
          }
        }),
      );
      setAttachments(resolved);
    } finally {
      setLoadingAttachments(false);
    }
  }, [content]);

  React.useEffect(() => {
    loadAttachments().catch(() => undefined);
  }, [loadAttachments]);

  const handleFileChange = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (!file || !content) return;
    setUploading(true);
    try {
      await uploadContentAttachment(content.id, file);
      await loadAttachments();
      toast.success("附件上传成功");
      onChanged?.();
    } catch (error) {
      toast.error("上传失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    } finally {
      setUploading(false);
    }
  };

  const handleDelete = async (attachment: {
    id: string;
    fileName: string;
  }) => {
    if (!content) return;
    const ok = await confirm({
      title: "删除附件",
      description: `确定要删除附件「${attachment.fileName}」吗？（归档，30 天后彻底删除）`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    setDeletingId(attachment.id);
    try {
      await deleteContentAttachment(content.id, attachment.id);
      setAttachments((prev) => prev.filter((item) => item.id !== attachment.id));
      await loadAttachments();
      toast.success("附件已归档");
      onChanged?.();
    } catch (error) {
      toast.error("删除失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    } finally {
      setDeletingId(null);
    }
  };

  const handleRestore = async (attachment: {
    id: string;
    fileName: string;
  }) => {
    if (!content) return;
    const ok = await confirm({
      title: "恢复附件",
      description: `确定要恢复附件「${attachment.fileName}」吗？`,
      confirmText: "恢复",
    });
    if (!ok) return;
    setDeletingId(attachment.id); // reuse loading state
    try {
      await restoreContentAttachment(content.id, attachment.id);
      await loadAttachments();
      toast.success("附件已恢复");
      onChanged?.();
    } catch (error) {
      toast.error("恢复失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    } finally {
      setDeletingId(null);
    }
  };

  const handlePurge = async (attachment: {
    id: string;
    fileName: string;
  }) => {
    if (!content) return;
    const ok = await confirm({
      title: "彻底删除附件",
      description: `确定要彻底删除附件「${attachment.fileName}」吗？此操作不可撤销，MinIO 对象也会被清理。`,
      confirmVariant: "destructive",
      confirmText: "彻底删除",
    });
    if (!ok) return;
    setPurgingId(attachment.id);
    try {
      await purgeContentAttachment(content.id, attachment.id);
      setAttachments((prev) => prev.filter((item) => item.id !== attachment.id));
      await loadAttachments();
      toast.success("附件已彻底删除");
      onChanged?.();
    } catch (error) {
      toast.error("彻底删除失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    } finally {
      setPurgingId(null);
    }
  };

  return (
    <Dialog open={Boolean(content)} onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="sm:max-w-[109.2rem] max-h-[85vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            <FileText className="size-5 shrink-0 text-primary" />
            <span className="min-w-0 truncate">{content?.title}</span>
          </DialogTitle>
          <DialogDescription>
            {content?.summary || "暂无摘要"}
          </DialogDescription>
        </DialogHeader>
        {content ? (
          <div className="grid gap-4">
            <div className="flex flex-wrap items-center gap-2">
              <TypeBadge type={content.type} />
              <StatusBadge status={content.status} />
              <VisibilityBadge visibility={content.visibility} />
            </div>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <p className="text-xs font-medium text-muted-foreground">创建时间</p>
                <p className="text-sm">
                  {formatDateTime(parseDateTime(content.createdAt))}
                </p>
              </div>
              <div className="space-y-1.5">
                <p className="text-xs font-medium text-muted-foreground">更新时间</p>
                <p className="text-sm">
                  {formatDateTime(parseDateTime(content.updatedAt))}
                </p>
              </div>
              <div className="space-y-1.5">
                <p className="text-xs font-medium text-muted-foreground">内容 ID</p>
                <p className="font-mono text-sm">{content.id}</p>
              </div>
              <div className="space-y-1.5">
                <p className="text-xs font-medium text-muted-foreground">标签</p>
                {content.tags && content.tags.length > 0 ? (
                  <div className="flex flex-wrap gap-1">
                    {content.tags.map((tag) => (
                      <Tag key={tag.id} name={tag.name} color={tag.color} />
                    ))}
                  </div>
                ) : (
                  <p className="text-sm text-muted-foreground">-</p>
                )}
              </div>
            </div>
            <div className="space-y-1.5">
              {content.bodyFormat ? (
                <>
                  <div className="flex items-center justify-between gap-3">
                    <p className="text-xs font-medium text-muted-foreground">正文预览</p>
                    <BodyFormatBadge bodyFormat={content.bodyFormat} />
                  </div>
                  {content.bodyFormat === "MARKDOWN" ? (
                    /* MarkdownArticleView：与文章详情页共用的正文展示封装
                       （图片灯箱 + 代码复制按钮 + 亮暗自动跟随 html.dark），
                       不再各自解析主题，避免弹窗与文章页观感不一致。 */
                    <div className="max-h-[24rem] overflow-auto rounded-md border bg-card p-4">
                      <MarkdownArticleView value={content.body} />
                    </div>
                  ) : content.bodyFormat === "HTML" ? (
                    <HtmlPreview
                      value={content.body || ""}
                      theme={theme}
                      className="h-72"
                    />
                  ) : (
                    <pre className="max-h-48 overflow-auto whitespace-pre-wrap rounded-md border bg-muted p-3 font-mono text-sm">
                      {content.body || "-"}
                    </pre>
                  )}
                </>
              ) : null}
            </div>
            <div className="space-y-2">
              <div className="flex items-center justify-between gap-3">
                <p className="text-xs font-medium text-muted-foreground">
                  附件（{attachments.length}）
                </p>
                <Permission resource="api.contents.attachment.manage">
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={uploading}
                    onClick={() => fileInputRef.current?.click()}
                  >
                    {uploading ? (
                      <Loader2 className="size-4 animate-spin" />
                    ) : (
                      <Upload className="size-4" />
                    )}
                    {uploading ? "上传中…" : "上传附件"}
                  </Button>
                  <input
                    ref={fileInputRef}
                    type="file"
                    className="hidden"
                    onChange={(event) => {
                      handleFileChange(event).catch(() => undefined);
                    }}
                  />
                </Permission>
              </div>
              <div className="max-h-[24rem] space-y-2 overflow-y-auto pr-1">
                {attachments.map((attachment) => {
                  const isArchived = Boolean(attachment.archived);
                  const isDeleting = deletingId === attachment.id;
                  const isPurging = purgingId === attachment.id;
                  return (
                    <div
                      key={attachment.id}
                      className={`flex items-start gap-1 ${isArchived ? "opacity-50" : ""}`}
                    >
                      <AttachmentPreview
                        url={attachment.url}
                        fileName={attachment.fileName}
                        mimeType={attachment.mimeType}
                        sizeBytes={attachment.sizeBytes}
                        className="min-w-0 flex-1"
                      />
                      <Permission resource="api.contents.attachment.manage">
                        {!isArchived ? (
                          <Button
                            type="button"
                            variant="ghost"
                            size="sm"
                            className="h-(--control-h-sm) w-(--control-h-sm) shrink-0 p-0 text-muted-foreground hover:text-destructive"
                            title="归档附件（软删除，30 天后彻底删除）"
                            disabled={isDeleting || isPurging}
                            onClick={() => {
                              handleDelete(attachment).catch(() => undefined);
                            }}
                          >
                            {isDeleting ? (
                              <Loader2 className="size-4 animate-spin" />
                            ) : (
                              <Trash2 className="size-4" />
                            )}
                          </Button>
                        ) : (
                          <div className="flex items-center gap-1">
                            <span className="text-xs text-muted-foreground shrink-0">已归档</span>
                            <Button
                              type="button"
                              variant="ghost"
                              size="sm"
                              className="h-(--control-h-sm) w-(--control-h-sm) shrink-0 p-0 text-muted-foreground hover:text-green-600"
                              title="恢复附件"
                              disabled={isDeleting || isPurging}
                              onClick={() => {
                                handleRestore(attachment).catch(() => undefined);
                              }}
                            >
                              {isDeleting ? (
                                <Loader2 className="size-4 animate-spin" />
                              ) : (
                                <ArchiveRestore className="size-4" />
                              )}
                            </Button>
                            <Button
                              type="button"
                              variant="ghost"
                              size="sm"
                              className="h-(--control-h-sm) w-(--control-h-sm) shrink-0 p-0 text-muted-foreground hover:text-destructive"
                              title="彻底删除附件（不可撤销）"
                              disabled={isDeleting || isPurging}
                              onClick={() => {
                                handlePurge(attachment).catch(() => undefined);
                              }}
                            >
                              {isPurging ? (
                                <Loader2 className="size-4 animate-spin" />
                              ) : (
                                <Trash2 className="size-4" />
                              )}
                            </Button>
                          </div>
                        )}
                      </Permission>
                    </div>
                  );
                })}
                {loadingAttachments ? (
                  <p className="text-sm text-muted-foreground">正在加载附件…</p>
                ) : null}
                {!loadingAttachments && !attachments.length ? (
                  <p className="text-sm text-muted-foreground">暂无附件</p>
                ) : null}
              </div>
            </div>
          </div>
        ) : null}
        <DialogFooter className="justify-between gap-2 sm:justify-between">
          <div className="flex flex-wrap items-center gap-2">
            {content?.status === "DRAFT" ? (
              <Permission resource="api.contents.publish">
                <Button
                  variant="outline"
                  disabled={transitioning !== null}
                  onClick={() => {
                    handleTransition("publish").catch(() => undefined);
                  }}
                >
                  {transitioning === "publish" ? (
                    <Loader2 className="size-4 animate-spin" />
                  ) : (
                    <Send className="size-4" />
                  )}
                  发布
                </Button>
              </Permission>
            ) : null}
            {content?.status === "PUBLISHED" ? (
              <>
                <Permission resource="api.contents.publish">
                  <Button
                    variant="outline"
                    disabled={transitioning !== null}
                    onClick={() => {
                      handleTransition("unpublish").catch(() => undefined);
                    }}
                  >
                    {transitioning === "unpublish" ? (
                      <Loader2 className="size-4 animate-spin" />
                    ) : (
                      <Undo2 className="size-4" />
                    )}
                    取消发布
                  </Button>
                </Permission>
                <Permission resource="api.contents.archive">
                  <Button
                    variant="outline"
                    disabled={transitioning !== null}
                    onClick={() => {
                      handleTransition("archive").catch(() => undefined);
                    }}
                  >
                    {transitioning === "archive" ? (
                      <Loader2 className="size-4 animate-spin" />
                    ) : (
                      <Archive className="size-4" />
                    )}
                    归档
                  </Button>
                </Permission>
              </>
            ) : null}
            {content?.status === "ARCHIVED" ? (
              <Permission resource="api.contents.archive">
                <Button
                  variant="outline"
                  disabled={transitioning !== null}
                  onClick={() => {
                    handleTransition("unarchive").catch(() => undefined);
                  }}
                >
                  {transitioning === "unarchive" ? (
                    <Loader2 className="size-4 animate-spin" />
                  ) : (
                    <ArchiveRestore className="size-4" />
                  )}
                  恢复
                </Button>
              </Permission>
            ) : null}
            {/* 生成分享链接在服务端按 api.contents.update 校验（与编辑同一权限） */}
            <Permission resource="api.contents.update">
              <Button
                variant="outline"
                disabled={!canShare}
                onClick={() => content && onShare(content)}
                title={
                  canShare
                    ? undefined
                    : "内容需发布且公开后才能生成分享链接"
                }
              >
                <Link2 className="size-4" />
                分享
              </Button>
            </Permission>
            <Button
              variant="outline"
              onClick={() => content && onShowRevisions(content)}
            >
              <History className="size-4" />
              版本历史
            </Button>
            <Button
              variant="outline"
              onClick={() => content && window.open(`/article/${content.id}`, '_blank')}
              title="在新标签页打开内容详情页"
            >
              <ExternalLink className="size-4" />
              打开详情页
            </Button>
          </div>
          <Button variant="outline" onClick={onClose}>
            关闭
          </Button>
        </DialogFooter>
        {content && !canShare ? (
          <p className="text-xs text-muted-foreground">
            提示：内容发布（状态=已发布）且公开（可见性=公开）后才能生成分享链接。
          </p>
        ) : null}
        <ConfirmDialog />
      </DialogContent>
    </Dialog>
  );
}
