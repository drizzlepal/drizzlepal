"use client";

import { FileText, History, Link2 } from "lucide-react";
import { useTheme } from "next-themes";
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
import { MarkdownPreview } from "@workspace/ui/components/markdown-preview";
import { HtmlPreview } from "@workspace/ui/components/html-preview";
import { AttachmentPreview } from "@workspace/ui/components/attachment-preview";
import type { Content } from "@/lib/models";
import { BodyFormatBadge, StatusBadge, TypeBadge, VisibilityBadge } from "./content-badges";
import { formatDateTime, parseDateTime } from "./date-utils";

interface ContentDetailDialogProps {
  content: Content | null;
  onClose: () => void;
  onShare: (content: Content) => void;
  onShowRevisions: (content: Content) => void;
}

export function ContentDetailDialog({
  content,
  onClose,
  onShare,
  onShowRevisions,
}: ContentDetailDialogProps) {
  const { resolvedTheme } = useTheme();
  const theme = resolvedTheme === "light" ? "light" : "dark";
  const canShare =
    content?.status === "PUBLISHED" && content?.visibility === "PUBLIC";

  return (
    <Dialog open={Boolean(content)} onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="sm:max-w-2xl">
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
              <div className="flex items-center justify-between gap-3">
                <p className="text-xs font-medium text-muted-foreground">正文预览</p>
                <BodyFormatBadge bodyFormat={content.bodyFormat || "PLAIN_TEXT"} />
              </div>
              {content.bodyFormat === "MARKDOWN" ? (
                <div className="max-h-[24rem] overflow-auto rounded-md border bg-card p-4">
                  <MarkdownPreview
                    value={content.body}
                    theme={theme}
                    className="h-full"
                  />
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
            </div>
            {content.attachments && content.attachments.length > 0 ? (
              <div className="space-y-2">
                <p className="text-xs font-medium text-muted-foreground">
                  附件（{content.attachments.length}）
                </p>
                <div className="space-y-2">
                  {content.attachments.map((attachment) => (
                    <AttachmentPreview
                      key={attachment.id}
                      url={attachment.url}
                      fileName={attachment.fileName}
                      mimeType={attachment.mimeType}
                      sizeBytes={attachment.sizeBytes}
                    />
                  ))}
                </div>
              </div>
            ) : null}
          </div>
        ) : null}
        <DialogFooter className="justify-between gap-2 sm:justify-between">
          <div className="flex items-center gap-2">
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
            <Button
              variant="outline"
              onClick={() => content && onShowRevisions(content)}
            >
              <History className="size-4" />
              版本历史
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
      </DialogContent>
    </Dialog>
  );
}
