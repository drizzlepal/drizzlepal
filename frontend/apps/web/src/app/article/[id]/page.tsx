import { notFound } from "next/navigation";
import { CalendarDays, Clock, Flame, User } from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import { MarkdownArticleView } from "@workspace/business-ui/components/markdown-article-view";
import { fetchContentById } from "@/lib/client/apis/content-api";
import { ArticleToc } from "@/components/article-toc";
import { ScrollReveal } from "@/components/scroll-reveal";
import { StepScrollButtons } from "@/components/step-scroll-buttons";
import { LazyComments } from "@/app/components/lazy-comments";
import { BackToHomeLink } from "@/app/components/home-state";
import {
  CONTENT_STATUS_LABELS,
  CONTENT_TYPE_LABELS,
  type Content,
  type ContentStatus,
  type ContentType,
} from "@workspace/domains-content/domain";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;

interface ContentDetailPageProps {
  params: Promise<{ id: string }>;
}

function readingMinutes(content: Content): number {
  const length = content.body?.length ?? 0;
  return Math.max(1, Math.ceil(length / 200));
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
    // 站点后缀由根布局 title.template 统一拼接（内容标题 · Drizzlepal）
    return {
      title: content.title,
      description: content.summary,
    };
  } catch {
    return { title: "内容详情" };
  }
}

export default async function ContentDetailPage({
  params,
}: ContentDetailPageProps) {
  const { id } = await params;

  const content = await fetchContentById(id);
  if (!content) {
    notFound();
  }

  const bodyFormat = (content.bodyFormat ?? "MARKDOWN").toUpperCase();

  // 摘要与正文首段重复（生成摘要时直接截断正文）→ 不展示摘要，
  // 避免「正文第一段又把摘要重复一遍」且截断处没有省略号的观感。
  const summary = content.summary?.trim() ?? "";
  const bodyHead = (content.body ?? "").replace(/\s+/g, " ").slice(0, 600);
  const summaryHead = summary.replace(/\s+/g, " ").slice(0, 30);
  const summaryDuplicated =
    summaryHead.length >= 12 && bodyHead.includes(summaryHead);

  return (
    <main className="min-h-full bg-background text-foreground w-full">
      <div className="mx-auto w-full max-w-[52rem] px-6 py-12">
        <article className="flex flex-col gap-6">
          {/* 吸顶块：返回首页 + 元信息条，整体吸附在顶部导航（h-16）正下方。
              背景必须不透明：半透明 + backdrop-blur 会透出滚过的正文。 */}
          <div
            data-article-sticky
            className="sticky top-16 z-30 -mx-6 border-b border-border/70 bg-background px-6"
          >
            {/* 带参返回首页：保留离开首页时的搜索/排序/标签筛选视图 */}
            <BackToHomeLink className="inline-flex items-center gap-1 py-2.5 text-xs text-muted-foreground hover:text-primary transition-colors">
              ← 返回首页
            </BackToHomeLink>
            <div className="flex flex-wrap items-center gap-x-4 gap-y-2 text-sm text-muted-foreground pb-3">
              <Badge variant="outline">
                {CONTENT_TYPE_LABELS[content.type as ContentType] ??
                  content.type}
              </Badge>
              <Badge variant="secondary">
                {CONTENT_STATUS_LABELS[content.status as ContentStatus] ??
                  content.status}
              </Badge>
              {content.heatScore != null && content.heatScore > 0 && (
                <span className="inline-flex items-center gap-1 rounded-full border border-primary/40 bg-primary/10 px-2.5 py-0.5 text-[0.6875rem] font-medium text-primary">
                  <Flame className="size-3" />
                  {content.heatScore} 次阅读
                </span>
              )}
              {content.authorName ? (
                <span className="inline-flex items-center gap-1.5">
                  <User className="size-3.5" />
                  {content.authorName}
                </span>
              ) : null}
              <span className="inline-flex items-center gap-1.5">
                <CalendarDays className="size-3.5" />
                {content.updatedAt
                  ? formatDate(content.updatedAt)
                  : formatDate(content.createdAt)}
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
          </div>

          {/* 主标题收紧版心内的上下留白：-mt-3/-mb-3 在 article gap-6 基础上各收 12px，
              标题更贴近上方标签栏与下方分隔线。 */}
          <header className="-mt-3 -mb-3 flex flex-col gap-4">
            <h1 className="text-xl font-semibold leading-snug tracking-[-0.03em] md:text-2xl">
              {content.title}
            </h1>
            {summary && !summaryDuplicated ? (
              <p className="text-base leading-7 text-muted-foreground">
                {summary}
              </p>
            ) : null}
          </header>

          <div className="border-t border-border/70 pt-8">
            {content.body ? (
              bodyFormat === "MARKDOWN" ? (
                /* MarkdownArticleView：公共正文展示封装（渲染 + 图片灯箱 + 代码复制按钮），
                   样式走 markdownStylesAuto（.dark .markdown-body 祖先选择器），跟随根节点
                   html 的 dark 类（theme-init 首帧前设置）。此前传外观 cookie 解析出的
                   serverTheme，不含导航栏实时切换的主题，「系统暗色 + 站点亮色」时会把
                   正文错渲染成暗色。 */
                <ScrollReveal>
                  <MarkdownArticleView value={content.body} />
                </ScrollReveal>
              ) : (
                <pre className="whitespace-pre-wrap break-words font-mono text-sm leading-6 text-foreground">
                  {content.body}
                </pre>
              )
            ) : (
              <p className="text-sm text-muted-foreground">
                本文没有正文内容。
              </p>
            )}
          </div>

          {content.attachments && content.attachments.length > 0 && (
            <div className="border-t border-border/70 pt-6 pb-4">
              <h2 className="text-sm font-semibold text-muted-foreground mb-3">
                附件
              </h2>
              <ul className="space-y-2">
                {content.attachments.map((attachment) => (
                  <li
                    key={attachment.id}
                    className="flex items-center gap-3 text-sm"
                  >
                    <span className="text-muted-foreground">
                      {attachment.fileName}
                    </span>
                    <span className="text-[0.6875rem] text-muted-foreground">
                      ({Math.round(attachment.sizeBytes / 1024)} KB)
                    </span>
                    {attachment.url ? (
                      <a
                        href={attachment.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        aria-label={`下载 ${attachment.fileName}`}
                        className="ml-auto text-primary underline underline-offset-4 hover:text-primary/80 transition-colors"
                      >
                        下载
                      </a>
                    ) : (
                      <span className="ml-auto text-xs text-muted-foreground/60">
                        下载链接不可用
                      </span>
                    )}
                  </li>
                ))}
              </ul>
            </div>
          )}

          {/* 左侧悬浮大纲导航（fixed 定位不占流内空间） */}
          <ArticleToc />

          {/* 文章评论区 */}
          <section className="border-t border-border/70 pt-12 mt-12">
            <h2 className="text-lg font-semibold text-foreground mb-4">文章评论</h2>
            <LazyComments targetType="ARTICLE" targetId={content.id} />
          </section>
        </article>
      </div>
      <StepScrollButtons />
    </main>
  );
}
