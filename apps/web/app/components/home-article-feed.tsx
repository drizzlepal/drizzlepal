"use client";

// 首页文章无限滚动流：初始卡片由 RSC 预渲染传入，后续页通过
// fetchContentPage（server action）在哨兵元素进入视口时自动追加。

import { useCallback, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { ArrowRight, CalendarDays, Clock, Loader2 } from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import type { ArticleCard } from "@/lib/article-card";
import { toArticleCard, isPublished } from "@/lib/article-card";
import { fetchContentPage } from "@/lib/content-api";

interface HomeArticleFeedProps {
  initialArticles: ArticleCard[];
  /** 初始页页码（RSC 已取好，从下一页开始追加） */
  initialPage: number;
  size: number;
  total: number;
}

export function HomeArticleFeed({
  initialArticles,
  initialPage,
  size,
  total,
}: HomeArticleFeedProps) {
  const initialTotalPages = Math.ceil(total / size);
  const [articles, setArticles] = useState(initialArticles);
  const [nextPage, setNextPage] = useState(
    initialPage < initialTotalPages ? initialPage + 1 : null,
  );
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const sentinelRef = useRef<HTMLDivElement>(null);

  const loadMore = useCallback(async () => {
    if (nextPage === null || loading) {
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const result = await fetchContentPage({ page: nextPage, size });
      setArticles((prev) => [
        ...prev,
        ...result.records.filter(isPublished).map(toArticleCard),
      ]);
      const totalPages = Math.ceil(result.total / result.size);
      setNextPage(result.page + 1 <= totalPages ? result.page + 1 : null);
    } catch {
      setError("加载更多文章失败，请稍后重试。");
      setNextPage(null);
    } finally {
      setLoading(false);
    }
  }, [nextPage, loading, size]);

  useEffect(() => {
    const sentinel = sentinelRef.current;
    if (!sentinel || nextPage === null) {
      return;
    }
    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          void loadMore();
        }
      },
      { rootMargin: "12rem 0px" },
    );
    observer.observe(sentinel);
    return () => observer.disconnect();
  }, [nextPage, loadMore]);

  return (
    <section className="flex flex-col gap-1 py-12">
      <div className="mb-4 flex items-center gap-2 text-sm text-muted-foreground">
        <ArrowRight className="size-4" />
        最新文章 · 共 {total} 篇
      </div>

      {articles.map((post) => (
        <Link
          key={post.slug}
          href={`/contents/${post.slug}`}
          className="group -mx-3 flex flex-col gap-2.5 rounded-2xl px-3 py-5 transition-colors hover:bg-muted/50"
        >
          <div className="flex flex-wrap items-center gap-x-3 gap-y-1.5 text-xs text-muted-foreground">
            <span className="inline-flex items-center gap-1.5">
              <CalendarDays className="size-3.5" />
              {post.date}
            </span>
            <span className="inline-flex items-center gap-1.5">
              <Clock className="size-3.5" />
              {post.readingMinutes} 分钟阅读
            </span>
            <span className="flex flex-wrap gap-1.5">
              {post.tags.map((tag) => (
                <Badge key={tag} variant="secondary">
                  {tag}
                </Badge>
              ))}
            </span>
          </div>

          <h2 className="text-xl font-semibold tracking-[-0.02em] text-foreground transition-colors group-hover:text-primary">
            {post.title}
          </h2>
          <p className="text-sm leading-6 text-muted-foreground">
            {post.summary}
          </p>
        </Link>
      ))}

      {nextPage !== null ? (
        <div
          ref={sentinelRef}
          className="flex items-center justify-center gap-2 py-8 text-sm text-muted-foreground"
        >
          {loading && !error ? (
            <>
              <Loader2 className="size-4 animate-spin" />
              正在加载更多文章…
            </>
          ) : (
            <span>滚动加载更多文章</span>
          )}
        </div>
      ) : (
        <div className="py-8 text-center text-sm text-muted-foreground">
          已显示全部 {Math.max(articles.length, total)} 篇文章
          {error && <p className="mt-2 text-destructive">{error}</p>}
        </div>
      )}
    </section>
  );
}
