// 文章卡片（纯展示，无客户端状态）：首页 RSC 与「加载更多」client island 共用。
// 放在非 "use client" 模块里，服务端渲染的初始卡片就不会被水合。

import { Fragment } from "react";
import Link from "next/link";
import { CalendarDays, Clock, Flame, User } from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import { cn } from "@workspace/ui/lib/utils";
import type { ArticleCard } from "@/lib/models/article-card";
import { parseHighlight } from "@/lib/models/article-card";

/**
 * 命中词文本：把 ES 高亮串按 <em> 标记拆段渲染。
 * 不用 dangerouslySetInnerHTML——其余 HTML 会被当作字面文本由 React 转义。
 */
export function HitText({
  text,
  bold = false,
  plain = false,
}: {
  text: string;
  bold?: boolean;
  plain?: boolean;
}) {
  return parseHighlight(text).map((segment, index) =>
    segment.em ? (
      <em
        key={index}
        className={
          plain
            ? "font-medium not-italic text-primary"
            : `rounded-sm bg-primary/10 px-0.5 not-italic text-primary ${bold ? "font-semibold" : "font-medium"}`
        }
      >
        {segment.text}
      </em>
    ) : (
      <Fragment key={index}>{segment.text}</Fragment>
    ),
  );
}

/** 文章卡片公共形态：信息流（含头条 featured 变体）与检索结果共用同一 markup。 */
export function FeedCard({
  post,
  featured = false,
}: {
  post: ArticleCard;
  featured?: boolean;
}) {
  const hi = post.highlight;
  const hasHighlightTitle = Boolean(hi?.title);
  const hasHighlightSummary = Boolean(hi?.summary);
  // 标题/摘要都未命中而正文命中时，展示正文命中片段，解释「为什么命中」
  const bodySnippet =
    !hasHighlightTitle && !hasHighlightSummary && hi?.body ? hi.body : null;
  return (
    <div data-feed-reveal>
      <Link
        href={`/article/${post.slug}`}
        data-feed-item
        className={cn(
          "group flex flex-col gap-2 rounded-2xl border px-3 py-5 transition-all duration-300 hover:-translate-y-0.5 hover:shadow-sm",
          featured
            ? "border-primary/25 bg-muted/40 gap-2.5 px-4 py-6 hover:border-primary/40"
            : "border-transparent hover:border-primary/15 hover:bg-muted/60",
        )}
      >
        <div className="flex flex-wrap items-center gap-x-3 gap-y-1.5 text-xs text-muted-foreground">
          {featured && (
            <span className="inline-flex items-center gap-1 rounded-full border border-primary/40 bg-primary/10 px-2.5 py-0.5 text-[0.6875rem] font-medium text-primary">
              <Flame className="size-3" />
              精选
            </span>
          )}
          {post.author && (
            <span className="inline-flex items-center gap-1.5">
              <User className="size-3.5" />
              {post.author}
            </span>
          )}
          <span className="inline-flex items-center gap-1.5">
            <CalendarDays className="size-3.5" />
            {post.date}
          </span>
          <span className="inline-flex items-center gap-1.5">
            <Clock className="size-3.5" />
            {post.readingMinutes} 分钟阅读
          </span>
          {post.heatScore != null && post.heatScore > 0 && (
            <span className="inline-flex items-center gap-1.5">
              <Flame className="size-3.5 text-primary" />
              {post.heatScore} 次阅读
            </span>
          )}
          <span className="flex flex-wrap gap-1.5">
            {post.tags.map((tag) => (
              <Badge key={tag} variant="secondary">
                {tag}
              </Badge>
            ))}
          </span>
        </div>

        <h2
          className={cn(
            "font-semibold tracking-[-0.02em] text-foreground transition-colors group-hover:text-primary",
            // 精选卡片标题 18px，普通列表 16px/行高 1.5，保留「精选略大」的层级
            featured ? "text-lg" : "text-base leading-normal",
          )}
        >
          {hi?.title ? <HitText text={hi.title} bold /> : post.title}
        </h2>
        <p
          className={cn(
            "text-muted-foreground",
            featured
              ? "text-[0.9375rem] leading-7 line-clamp-3"
              : "text-sm leading-6 line-clamp-2",
          )}
        >
          {hi?.summary ? <HitText text={hi.summary} /> : post.summary}
        </p>
        {bodySnippet && (
          <p className="border-l-2 border-primary/30 pl-2 text-xs leading-5 text-muted-foreground line-clamp-2">
            <HitText text={bodySnippet} plain />
          </p>
        )}
      </Link>
    </div>
  );
}
