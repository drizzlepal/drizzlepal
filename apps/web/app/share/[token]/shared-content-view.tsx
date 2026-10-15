"use client";

import { FileText } from "lucide-react";
import { useTheme } from "next-themes";
import { Tag } from "@workspace/business-ui/components/tag";
import { Button } from "@workspace/ui/components/button";
import { MarkdownPreview } from "@workspace/ui/components/markdown-preview";
import { HtmlPreview } from "@workspace/ui/components/html-preview";
import { AttachmentPreview } from "@workspace/ui/components/attachment-preview";
import type { Content } from "@workspace/domains-content/domain";
import {
  BodyFormatBadge,
  StatusBadge,
  TypeBadge,
  VisibilityBadge,
} from "@workspace/business-ui/components/content-badges";
import { formatDateTime, parseDateTime } from "@workspace/commons/utils/date";

interface SharedContentViewProps {
  content: Content | null;
}

export function SharedContentView({ content }: SharedContentViewProps) {
  const { resolvedTheme } = useTheme();
  const theme = resolvedTheme === "light" ? "light" : "dark";

  return (
    <main className="mx-auto w-full max-w-3xl px-4 py-8">
      {!content ? (
        <div className="rounded-lg border border-dashed px-6 py-16 text-center">
          <FileText className="mx-auto size-8 text-muted-foreground" />
          <p className="mt-3 text-sm font-medium">内容不存在或链接已失效</p>
          <p className="mt-1 text-xs text-muted-foreground">
            分享链接可能已过期，请联系分享者重新生成。
          </p>
          <Button
            variant="outline"
            size="sm"
            className="mt-4"
            onClick={() => {
              window.location.href = "/";
            }}
          >
            返回首页
          </Button>
        </div>
      ) : (
        <article className="grid gap-4">
          <header className="space-y-2">
            <div className="flex flex-wrap items-center gap-2">
              <TypeBadge type={content.type} />
              <StatusBadge status={content.status} />
              <VisibilityBadge visibility={content.visibility} />
            </div>
            <h1 className="text-2xl font-semibold">{content.title}</h1>
            {content.summary ? (
              <p className="text-sm text-muted-foreground">{content.summary}</p>
            ) : null}
            {content.tags && content.tags.length > 0 ? (
              <div className="flex flex-wrap gap-1">
                {content.tags.map((tag) => (
                  <Tag key={tag.id} name={tag.name} color={tag.color} />
                ))}
              </div>
            ) : null}
          </header>

          {content.bodyFormat ? (
            <div className="space-y-1.5">
              <div className="flex items-center justify-between gap-3">
                <p className="text-xs font-medium text-muted-foreground">正文</p>
                <BodyFormatBadge bodyFormat={content.bodyFormat} />
              </div>
              {content.bodyFormat === "MARKDOWN" ? (
                <MarkdownPreview value={content.body} theme={theme} />
              ) : content.bodyFormat === "HTML" ? (
                <HtmlPreview value={content.body || ""} theme={theme} />
              ) : (
                <pre className="overflow-auto whitespace-pre-wrap rounded-md border bg-muted p-3 font-mono text-sm">
                  {content.body || "-"}
                </pre>
              )}
            </div>
          ) : null}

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

          <footer className="text-xs text-muted-foreground">
            发布者：{content.createdBy || content.ownerId || "-"} · 更新时间：
            {formatDateTime(parseDateTime(content.updatedAt))}
          </footer>
        </article>
      )}
    </main>
  );
}
