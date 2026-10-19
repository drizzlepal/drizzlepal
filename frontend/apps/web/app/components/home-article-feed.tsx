"use client";

// 首页文章无限滚动流：初始卡片由 RSC 预渲染传入，后续页通过
// fetchContentPage（server action）追加。
// 节奏是严格手势驱动：每批加载后哨兵必须先离开视口（用户滚回去），
// 再滑到底才解锁下一批——停在底部不会连发取完。

import { useCallback, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { animate, stagger } from "animejs";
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
  const feedRef = useRef<HTMLElement>(null);
  // 已做过「归位」动画的卡片数：mount 时动画初始一批，之后只动画新追加的批次。
  const settledRef = useRef(0);
  // 哨兵「准星」：true = 哨兵再次进入视口时允许加载下一批。
  // 加载一批后立即熄灭，哨兵离开视口（用户滚回去）才重新点亮。
  const armedRef = useRef(true);

  const loadMore = useCallback(async () => {
    if (nextPage === null || loading) {
      return;
    }
    armedRef.current = false;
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
        const intersecting = entries.some((entry) => entry.isIntersecting);
        if (!intersecting) {
          // 哨兵离开视口：重新点亮准星，等待下一次滑到底
          armedRef.current = true;
          return;
        }
        if (armedRef.current) {
          void loadMore();
        }
      },
      { rootMargin: "192px 0px" },
    );
    observer.observe(sentinel);
    return () => observer.disconnect();
  }, [nextPage, loadMore]);

  // anime.js 归位动画：卡片自下方淡入上浮到原位，同批 stagger 交错。
  // prefers-reduced-motion 时直接标记已就位、跳过动画。
  useEffect(() => {
    if (settledRef.current === articles.length) {
      return;
    }
    const start = settledRef.current;
    settledRef.current = articles.length;
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      return;
    }
    const cards = feedRef.current?.querySelectorAll<HTMLElement>("[data-feed-item]");
    if (!cards) {
      return;
    }
    animate(Array.from(cards).slice(start), {
      opacity: [0, 1],
      translateY: [28, 0],
      duration: 600,
      ease: "outExpo",
      delay: stagger(70, { start: start === 0 ? 120 : 0 }),
    });
  }, [articles]);

  return (
    <section ref={feedRef} className="flex flex-col gap-1 py-12">
      <div className="mb-4 flex items-center gap-2 text-sm text-muted-foreground">
        <ArrowRight className="size-4" />
        最新文章 · 共 {total} 篇
      </div>

      {articles.map((post) => (
        <Link
          key={post.slug}
          href={`/contents/${post.slug}`}
          data-feed-item
          className="group -mx-3 flex flex-col gap-2.5 rounded-2xl border border-transparent px-3 py-5 transition-all duration-300 hover:-translate-y-0.5 hover:border-primary/15 hover:bg-muted/60 hover:shadow-sm"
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
