"use client";

// 首页「加载更多」客户端孤岛：首屏卡片由 RSC 渲染（不水合），这里只负责
// 追加后续页 + 滚动哨兵。节奏仍是手势驱动：每批加载后哨兵必须先离开视口，
// 再滑到底才解锁下一批——停在底部不会连发取完。

import { useCallback, useEffect, useRef, useState } from "react";
import { Loader2 } from "lucide-react";
import type { ArticleCard } from "@/lib/models/article-card";
import { isPublished, toArticleCard } from "@/lib/models/article-card";
import { fetchContentPage } from "@/lib/client/apis/content-api";
import { FeedCard } from "@/app/components/feed-card";

interface FeedLoadMoreProps {
  /** 首屏已渲染的页码（从这里 +1 开始追加）。 */
  initialPage: number;
  /** 首屏已渲染的条数，用于计算「已显示全部」。 */
  initialCount: number;
  size: number;
  total: number;
  tagIds: string[];
  keyword?: string;
  /** 与首屏一致的排序策略（费曼学习法等，追加页必须保持同序）。 */
  sort?: "HEAT" | "LATEST" | "FEYNMAN";
}

export function FeedLoadMore({ initialPage, initialCount, size, total, tagIds, keyword, sort }: FeedLoadMoreProps) {
  const initialTotalPages = Math.ceil(total / size);
  const [appended, setAppended] = useState<ArticleCard[]>([]);
  const [nextPage, setNextPage] = useState<number | null>(
    initialPage < initialTotalPages ? initialPage + 1 : null,
  );
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const sentinelRef = useRef<HTMLDivElement>(null);
  const armedRef = useRef(true);

  // 筛选条件（搜索词/标签/排序）变化时重置已追加的文章：旧筛选下的追加列表
  // 若不清空会与新筛选的服务端首屏混排。用 ref 记录上次筛选元组做变更检测——
  // 不能直接依赖 props 触发重置：Activity 保活重新可见时 effect 都会重跑，
  // 筛选未变必须跳过，否则会把保留下来的追加状态误清空。
  const filtersKey = `${keyword ?? ""}|${tagIds.join(",")}|${sort ?? "HEAT"}`;
  const lastFiltersRef = useRef(filtersKey);
  useEffect(() => {
    if (lastFiltersRef.current === filtersKey) {
      return;
    }
    lastFiltersRef.current = filtersKey;
    setAppended([]);
    setError(null);
    setNextPage(initialPage < initialTotalPages ? initialPage + 1 : null);
    armedRef.current = true;
  }, [filtersKey, initialPage, initialTotalPages]);

  const loadMore = useCallback(async () => {
    if (nextPage === null || loading) {
      return;
    }
    armedRef.current = false;
    setLoading(true);
    setError(null);
    try {
      const result = await fetchContentPage({
        page: nextPage,
        size,
        scope: "public",
        ...(keyword ? { keyword, search: true } : {}),
        ...(tagIds.length ? { tagIds } : {}),
        ...(sort && sort !== "HEAT" ? { sort } : {}),
      });
      setAppended((prev) => [...prev, ...result.records.filter(isPublished).map(toArticleCard)]);
      const totalPages = Math.ceil(result.total / result.size);
      setNextPage(result.page + 1 <= totalPages ? result.page + 1 : null);
    } catch {
      setError("加载更多文章失败，请稍后重试。");
      setNextPage(null);
    } finally {
      setLoading(false);
    }
  }, [nextPage, loading, size, tagIds, keyword, sort]);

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

  return (
    <>
      {appended.map((post) => (
        <FeedCard key={post.slug} post={post} />
      ))}

      {nextPage !== null && (
        <div ref={sentinelRef} className="flex items-center justify-center gap-2 py-8 text-sm text-muted-foreground">
          {loading && !error ? (
            <>
              <Loader2 className="size-4 animate-spin" />
              正在加载更多文章…
            </>
          ) : (
            <span>滚动加载更多文章</span>
          )}
        </div>
      )}

      {nextPage === null && appended.length > 0 && (
        <div className="py-8 text-center text-sm text-muted-foreground">
          已显示全部 {initialCount + appended.length} 篇文章
          {error && <p className="mt-2 text-destructive">{error}</p>}
        </div>
      )}

      {error && nextPage === null && (
        <p className="py-2 text-center text-sm text-destructive" role="alert">
          {error}
        </p>
      )}
    </>
  );
}
