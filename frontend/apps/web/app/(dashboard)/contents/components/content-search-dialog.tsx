"use client";

import { Loader2, Search } from "lucide-react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import type { Content } from "@workspace/domains-content/domain";
import { ContentBodyFormatBadge as BodyFormatBadge, ContentTypeBadge as TypeBadge } from "@workspace/business-ui/components/content-badges";
import { HighlightText } from "./content-highlight";
import { formatDateTime, parseDateTime } from "@workspace/commons/utils/date";

interface ContentSearchDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  keyword: string;
  loading: boolean;
  results: Content[];
  onSelect: (content: Content) => void;
}

export function ContentSearchDialog({
  open,
  onOpenChange,
  keyword,
  loading,
  results,
  onSelect,
}: ContentSearchDialogProps) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-4xl">
        <DialogHeader>
          <DialogTitle>全文检索结果</DialogTitle>
          <DialogDescription>
            关键词“{keyword || "-"}”的命中结果，最多展示前 100 条。点击任意结果会直接打开内容预览。
          </DialogDescription>
        </DialogHeader>

        <div className="max-h-[36rem] overflow-auto">
          {loading ? (
            <div className="flex min-h-60 items-center justify-center gap-2 text-sm text-muted-foreground">
              <Loader2 className="size-4 animate-spin" />
              正在检索内容…
            </div>
          ) : results.length === 0 ? (
            <div className="flex min-h-60 flex-col items-center justify-center gap-3 text-center text-sm text-muted-foreground">
              <Search className="size-8" />
              <div className="space-y-1">
                <p className="font-medium text-foreground">未找到命中结果</p>
                <p>试试更换关键词，或缩小标签/类型筛选范围。</p>
              </div>
            </div>
          ) : (
            <div className="space-y-3 pr-1">
              {results.map((content) => (
                <button
                  key={content.id}
                  type="button"
                  className="flex w-full flex-col gap-2 rounded-lg border border-border bg-background px-4 py-3 text-left transition-colors hover:bg-muted/50"
                  onClick={() => onSelect(content)}
                >
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div className="min-w-0 flex-1">
                      <HighlightText
                        value={content.highlight?.title || content.title}
                        className="block truncate text-sm font-semibold [&_em]:rounded-[0.25rem] [&_em]:bg-red-500/12 [&_em]:px-1 [&_em]:font-semibold [&_em]:text-red-600 [&_em]:not-italic dark:[&_em]:text-red-400 [&_mark]:rounded-[0.25rem] [&_mark]:bg-red-500/12 [&_mark]:px-1 [&_mark]:text-red-600 dark:[&_mark]:text-red-400"
                      />
                    </div>
                    <span className="shrink-0 text-xs text-muted-foreground">
                      {formatDateTime(parseDateTime(content.updatedAt))}
                    </span>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <TypeBadge type={content.type} />
                    <BodyFormatBadge bodyFormat={content.bodyFormat || "PLAIN_TEXT"} />
                    {content.attachments?.length ? (
                      <span className="text-[0.6875rem] text-muted-foreground">
                        {content.attachments.length} 个附件
                      </span>
                    ) : null}
                  </div>

                  {content.highlight?.summary || content.summary ? (
                    <HighlightText
                      value={content.highlight?.summary || content.summary}
                      className="block truncate text-xs text-muted-foreground [&_em]:rounded-[0.25rem] [&_em]:bg-red-500/12 [&_em]:px-1 [&_em]:font-medium [&_em]:text-red-600 [&_em]:not-italic dark:[&_em]:text-red-400 [&_mark]:rounded-[0.25rem] [&_mark]:bg-red-500/12 [&_mark]:px-1 [&_mark]:text-red-600 dark:[&_mark]:text-red-400"
                    />
                  ) : null}

                  {content.highlight?.body ? (
                    <HighlightText
                      value={content.highlight.body}
                      className="block truncate text-[0.75rem] text-muted-foreground/90 [&_em]:rounded-[0.25rem] [&_em]:bg-red-500/12 [&_em]:px-1 [&_em]:font-medium [&_em]:text-red-600 [&_em]:not-italic dark:[&_em]:text-red-400 [&_mark]:rounded-[0.25rem] [&_mark]:bg-red-500/12 [&_mark]:px-1 [&_mark]:text-red-600 dark:[&_mark]:text-red-400"
                    />
                  ) : null}
                </button>
              ))}
            </div>
          )}
        </div>
      </DialogContent>
    </Dialog>
  );
}
