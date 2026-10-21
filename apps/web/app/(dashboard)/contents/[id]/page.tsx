import { notFound } from "next/navigation";
import Link from "next/link";
import { ArrowLeft, CalendarDays, Clock } from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import { MarkdownPreview } from "@workspace/ui/components/markdown-preview";
import { fetchContentById } from "@/lib/content-api";
import {
  CONTENT_STATUS_LABELS,
  CONTENT_TYPE_LABELS,
  type Content,
  type ContentStatus,
  type ContentType,
} from "@workspace/domains-content/domain";

export const dynamic = "force-dynamic";

interface ContentDetailPageProps {
  params: Promise<{ id: string }>;
}

function readingMinutes(content: Content): number {
  const length = content.body?.length ?? 0;
  return Math.max(1, Math.ceil(length / 400));
}

function formatDate(value: string): string {
  return new Date(value).toLocaleDateString("zh-CN", {
    year: "numeric",
    month: "long",
    day: "numeric",
  });
}

export async function generateMetadata({ params }: ContentDetailPageProps) {
  const { id } = await params;
  try {
    const content = await fetchContentById(id);
    return { title: `${content.title} · 内容中心 · Drizzlepal`, description: content.summary };
  } catch {
    return { title: "内容详情 · Drizzlepal" };
  }
}

export default async function ContentDetailPage({ params }: ContentDetailPageProps) {
  const { id } = await params;

  let content: Content;
  try {
    content = await fetchContentById(id);
  } catch {
    notFound();
  }

  const bodyFormat = (content.bodyFormat ?? "MARKDOWN").toUpperCase();

  return (
    <div className="min-h-full bg-background text-foreground">
      <div className="mx-auto w-full max-w-3xl px-6 py-12">
        <article className="flex flex-col gap-6">
          {/* 文章元信息：粘性布局在文章容器级别，滚动正文时固定在顶部，不参与正文滚动 */}
          <div className="sticky top-0 z-20 bg-background/95 flex flex-wrap items-center gap-x-4 gap-y-2 text-sm text-muted-foreground py-3">
            <Badge variant="outline">
              {CONTENT_TYPE_LABELS[content.type as ContentType] ?? content.type}
            </Badge>
            <Badge variant="secondary">
              {CONTENT_STATUS_LABELS[content.status as ContentStatus] ?? content.status}
            </Badge>
            <span className="inline-flex items-center gap-1.5">
              <CalendarDays className="size-3.5" />
              {content.updatedAt ? formatDate(content.updatedAt) : formatDate(content.createdAt)}
            </span>
            <span className="inline-flex items-center gap-1.5">
              <Clock className="size-3.5" />
              {readingMinutes(content)} 分钟阅读
            </span>
            {content.tags && content.tags.length > 0 ? (
              <span className="flex flex-wrap gap-1.5">
                {content.tags.map((tag) => (
                  <Badge key={tag.id} variant="outline">
                    {tag.name}
                  </Badge>
                ))}
              </span>
            ) : null}
          </div>

          <header className="flex flex-col gap-4">
            <h1 className="text-3xl font-semibold tracking-[-0.03em] sm:text-4xl">
              {content.title}
            </h1>
            {content.summary ? (
              <p className="text-base leading-7 text-muted-foreground">{content.summary}</p>
            ) : null}
          </header>

          <div className="border-t border-border/70 pt-8">
            {content.body ? (
              bodyFormat === "MARKDOWN" ? (
                <MarkdownPreview value={content.body} />
              ) : (
                <pre className="whitespace-pre-wrap break-words font-mono text-sm leading-6 text-foreground">
                  {content.body}
                </pre>
              )
            ) : (
              <p className="text-sm text-muted-foreground">本文没有正文内容。</p>
            )}
          </div>
        </article>

        <div className="mt-14">
          <Link
            href="/contents"
            className="inline-flex items-center gap-1.5 text-sm text-muted-foreground transition-colors hover:text-foreground"
          >
            <ArrowLeft className="size-4" />
            返回内容列表
          </Link>
        </div>
      </div>
    </div>
  );
}
