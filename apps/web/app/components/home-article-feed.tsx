"use client";

// 首页文章无限滚动流：初始卡片由 RSC 预渲染传入，后续页通过
// fetchContentPage（server action）追加。
// 节奏是严格手势驱动：每批加载后哨兵必须先离开视口（用户滚回去），
// 再滑到底才解锁下一批——停在底部不会连发取完。

import { Fragment, useCallback, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { animate, stagger } from "animejs";
import { ArrowRight, CalendarDays, Clock, Loader2, Search, SearchX, User, X } from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import type { ArticleCard } from "@/lib/article-card";
import { parseHighlight, toArticleCard, isPublished } from "@/lib/article-card";
import { fetchContentPage } from "@/lib/content-api";

interface HomeArticleFeedProps {
  initialArticles: ArticleCard[];
  /** 初始页页码（RSC 已取好，从下一页开始追加） */
  initialPage: number;
  size: number;
  total: number;
}

/** 文章卡片公共形态：信息流与检索结果共用同一 markup 与 hover 反馈。 */
function FeedCard({ post }: { post: ArticleCard }) {
  const hi = post.highlight;
  const hasHighlightTitle = Boolean(hi?.title);
  const hasHighlightSummary = Boolean(hi?.summary);
  // 标题/摘要都未命中而正文命中时，展示正文命中片段，解释「为什么命中」
  const bodySnippet = !hasHighlightTitle && !hasHighlightSummary && hi?.body ? hi.body : null;
  return (
    <Link
      href={`/contents/${post.slug}`}
      target="_blank"
      rel="noopener noreferrer"
      data-feed-item
      className="group -mx-3 flex flex-col gap-2.5 rounded-2xl border border-transparent px-3 py-5 transition-all duration-300 hover:-translate-y-0.5 hover:border-primary/15 hover:bg-muted/60 hover:shadow-sm"
    >
      <div className="flex flex-wrap items-center gap-x-3 gap-y-1.5 text-xs text-muted-foreground">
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
        <span className="flex flex-wrap gap-1.5">
          {post.tags.map((tag) => (
            <Badge key={tag} variant="secondary">
              {tag}
            </Badge>
          ))}
        </span>
      </div>

      <h2 className="text-xl font-semibold tracking-[-0.02em] text-foreground transition-colors group-hover:text-primary">
        {hi?.title ? <HitText text={hi.title} bold /> : post.title}
      </h2>
      <p className="text-sm leading-6 text-muted-foreground">
        {hi?.summary ? <HitText text={hi.summary} /> : post.summary}
      </p>
      {bodySnippet && (
        <p className="border-l-2 border-primary/30 pl-2 text-xs leading-5 text-muted-foreground line-clamp-2">
          <HitText text={bodySnippet} plain />
        </p>
      )}
    </Link>
  );
}

/**
 * 命中词文本：把 ES 高亮串按 <em> 标记拆段渲染。
 * 不用 dangerouslySetInnerHTML——其余 HTML 会被当作字面文本由 React 转义。
 */
function HitText({ text, bold = false, plain = false }: { text: string; bold?: boolean; plain?: boolean }) {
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
  const searchRef = useRef<HTMLDivElement>(null);
  // 已做过「归位」动画的卡片数：mount 时动画初始一批，之后只动画新追加的批次。
  const settledRef = useRef(0);

  // 全文检索：/api/contents 的 search=true 走后端检索（ES 未建索引时自动降级 DB）。
  const [query, setQuery] = useState("");
  const [results, setResults] = useState<ArticleCard[] | null>(null);
  const [resultTotal, setResultTotal] = useState(0);
  const [searching, setSearching] = useState(false);
  const [searchError, setSearchError] = useState<string | null>(null);
  const searchSeqRef = useRef(0);
  const lastSearchRef = useRef("");
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const runSearch = useCallback(async (raw: string) => {
    const kw = raw.trim();
    if (timerRef.current) {
      clearTimeout(timerRef.current);
      timerRef.current = null;
    }
    if (!kw) {
      lastSearchRef.current = "";
      searchSeqRef.current += 1;
      setResults(null);
      setSearchError(null);
      setSearching(false);
      return;
    }
    if (kw === lastSearchRef.current) {
      return;
    }
    lastSearchRef.current = kw;
    const seq = ++searchSeqRef.current;
    setSearching(true);
    try {
      const page = await fetchContentPage({ page: 1, size: 50, keyword: kw, search: true, scope: "public" });
      if (searchSeqRef.current !== seq) {
        return;
      }
      setResults(page.records.filter(isPublished).map(toArticleCard));
      setResultTotal(page.total);
      setSearchError(null);
    } catch {
      if (searchSeqRef.current !== seq) {
        return;
      }
      setResults(null);
      setSearchError("检索失败，请稍后重试。");
    } finally {
      if (searchSeqRef.current === seq) {
        setSearching(false);
      }
    }
  }, []);

  // 输入 400ms 去抖后自动检索；置空立即复位默认信息流。
  useEffect(() => {
    const kw = query.trim();
    if (!kw) {
      void runSearch("");
      return;
    }
    timerRef.current = setTimeout(() => {
      void runSearch(kw);
    }, 400);
    return () => {
      if (timerRef.current) {
        clearTimeout(timerRef.current);
      }
    };
  }, [query, runSearch]);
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
      const result = await fetchContentPage({ page: nextPage, size, scope: "public" });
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

  // 检索命中列表：每次新结果都做一轮快速淡入上浮（比默认流更快更轻）。
  useEffect(() => {
    if (results === null) {
      return;
    }
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      return;
    }
    const cards = searchRef.current?.querySelectorAll<HTMLElement>("[data-feed-item]");
    if (!cards || cards.length === 0) {
      return;
    }
    animate(Array.from(cards), {
      opacity: [0, 1],
      translateY: [20, 0],
      duration: 450,
      ease: "outExpo",
      delay: stagger(45),
    });
  }, [results]);

  return (
    <section ref={feedRef} className="flex flex-col gap-1 py-12">
      <div className="mb-4 flex items-center gap-2 text-sm text-muted-foreground">
        <ArrowRight className="size-4" />
        {results !== null ? "检索结果" : `最新文章 · 共 ${total} 篇`}
      </div>

      <form
        onSubmit={(event) => {
          event.preventDefault();
          void runSearch(query);
        }}
        className="mb-2 flex items-center gap-2.5 rounded-2xl border border-border/70 bg-muted/40 px-4 py-3 transition-colors focus-within:border-primary/40 focus-within:bg-background"
      >
        <Search className="size-4 shrink-0 text-muted-foreground" />
        <label htmlFor="home-article-search" className="sr-only">
          全文检索文章
        </label>
        <input
          id="home-article-search"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="搜索文章标题、摘要与正文…"
          className="w-full bg-transparent text-sm text-foreground outline-none placeholder:text-muted-foreground"
        />
        {searching && <Loader2 className="size-4 shrink-0 animate-spin text-muted-foreground" />}
        {query !== "" && !searching && (
          <button
            type="button"
            aria-label="清空检索输入"
            onClick={() => setQuery("")}
            className="rounded-full p-0.5 text-muted-foreground transition-colors hover:bg-muted/80 hover:text-foreground"
          >
            <X className="size-4" />
          </button>
        )}
      </form>

      {results !== null ? (
        <div ref={searchRef}>
          {searchError ? (
            <div className="flex flex-col items-center gap-3 py-16 text-center">
              <SearchX className="size-8 text-muted-foreground/60" />
              <p className="text-sm text-destructive">{searchError}</p>
              <button
                type="button"
                onClick={() => setQuery("")}
                className="rounded-full border border-border/70 px-4 py-1.5 text-xs text-muted-foreground transition-colors hover:bg-muted/60 hover:text-foreground"
              >
                返回全部文章
              </button>
            </div>
          ) : results.length === 0 ? (
            <div className="flex flex-col items-center gap-2 py-16 text-center text-sm text-muted-foreground">
              <SearchX className="size-8 text-muted-foreground/60" />
              <p>没有找到与「{lastSearchRef.current}」相关的已发布文章</p>
            </div>
          ) : (
            <>
              <p className="mb-4 text-sm text-muted-foreground">
                「{lastSearchRef.current}」· 共 {resultTotal} 篇命中
              </p>
              <div data-search-list className="flex flex-col gap-1">
                {results.map((post) => (
                  <FeedCard key={post.slug} post={post} />
                ))}
              </div>
            </>
          )}
        </div>
      ) : (
        <div data-feed-list className="flex flex-col gap-1">
          {articles.map((post) => (
            <FeedCard key={post.slug} post={post} />
          ))}

          {nextPage !== null && (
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
          )}

          {nextPage === null && (
            <div className="py-8 text-center text-sm text-muted-foreground">
              已显示全部 {Math.max(articles.length, total)} 篇文章
              {error && <p className="mt-2 text-destructive">{error}</p>}
            </div>
          )}
        </div>
      )}
    </section>
  );
}
