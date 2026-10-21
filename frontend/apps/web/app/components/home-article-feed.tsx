"use client";

// 首页文章无限滚动流：初始卡片由 RSC 预渲染传入，后续页通过
// fetchContentPage（server action）追加。
// 节奏是严格手势驱动：每批加载后哨兵必须先离开视口（用户滚回去），
// 再滑到底才解锁下一批——停在底部不会连发取完。

import { Fragment, useCallback, useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import { animate, stagger } from "animejs";
import { ArrowRight, CalendarDays, Clock, Flame, Loader2, RotateCcw, Search, SearchX, User, X } from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import { cn } from "@workspace/ui/lib/utils";
import type { ArticleCard, TagPill } from "@/lib/article-card";
import { parseHighlight, toArticleCard, isPublished } from "@/lib/article-card";
import { fetchContentPage } from "@/lib/content-api";
import { HomeTagCloud } from "@/app/components/home-tag-cloud";

interface HomeArticleFeedProps {
  initialArticles: ArticleCard[];
  /** 初始页页码（RSC 已取好，从下一页开始追加） */
  initialPage: number;
  size: number;
  total: number;
  /** 标签云 pills（RSC 从公开口径聚合，含真实计数），供侧边栏筛选。 */
  pills: TagPill[];
}

/** 文章卡片公共形态：信息流（含头条 featured 变体）与检索结果共用同一 markup。 */
function FeedCard({ post, featured = false }: { post: ArticleCard; featured?: boolean }) {
  const hi = post.highlight;
  const hasHighlightTitle = Boolean(hi?.title);
  const hasHighlightSummary = Boolean(hi?.summary);
  // 标题/摘要都未命中而正文命中时，展示正文命中片段，解释「为什么命中」
  const bodySnippet = !hasHighlightTitle && !hasHighlightSummary && hi?.body ? hi.body : null;
  return (
    <Link
      href={`/article/${post.slug}`}
      target="_blank"
      rel="noopener noreferrer"
      data-feed-item
      className={cn(
        "group -mx-3 flex flex-col gap-2.5 rounded-2xl border px-3 py-5 transition-all duration-300 hover:-translate-y-0.5 hover:shadow-sm",
        featured
          ? "border-primary/25 bg-muted/40 gap-3 px-4 py-6 hover:border-primary/40"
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
          featured ? "text-2xl" : "text-xl",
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
  pills,
}: HomeArticleFeedProps) {
  const initialTotalPages = Math.ceil(total / size);
  const [articles, setArticles] = useState(initialArticles);
  const [nextPage, setNextPage] = useState(
    initialPage < initialTotalPages ? initialPage + 1 : null,
  );
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [feedTotal, setFeedTotal] = useState(total);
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
  /** 最近一次成功发起检索的纯关键字（展示用；lastSearchRef 含 tag 维度做去重）。*/
  const lastKwRef = useRef("");
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  // 侧边栏标签云多选筛选：直接存 tag id（无类别级联，树形语义已不需要）。
  const [selectedTagIds, setSelectedTagIds] = useState<string[]>([]);
  const pillMap = useMemo(() => new Map(pills.map((pill) => [pill.id, pill])), [pills]);
  // 过滤条件全部经 ref 读取，检索回调保持稳定引用（不因选签变化重建）。
  const tagIdsRef = useRef<string[]>([]);
  useEffect(() => {
    tagIdsRef.current = selectedTagIds;
  });
  // 过滤/检索共用的哨兵准星与请求序号：与检索互为序号作废，防止两路响应先后回包赛跑。
  const filterSeqRef = useRef(0);
  const armedRef = useRef(true);
  const firstRunRef = useRef(true);
  const [filtering, setFiltering] = useState(false);

  // 按当前标签（可空）重拉第 1 页替换默认信息流；清选时直接复位为 SSR 初始数据。
  const refetchDefault = useCallback(
    async (ids: string[]) => {
      if (ids.length === 0) {
        filterSeqRef.current += 1;
        searchSeqRef.current += 1;
        setResults(null);
        setFeedTotal(total);
        setArticles(initialArticles);
        settledRef.current = initialArticles.length;
        armedRef.current = true;
        setNextPage(initialPage < initialTotalPages ? initialPage + 1 : null);
        setFiltering(false);
        return;
      }
      const seq = ++filterSeqRef.current;
      searchSeqRef.current += 1;
      setFiltering(true);
      setError(null);
      try {
        const result = await fetchContentPage({
          page: 1,
          size,
          scope: "public",
          tagIds: ids,
        });
        if (filterSeqRef.current !== seq) {
          return;
        }
        const next = result.records.filter(isPublished).map(toArticleCard);
        settledRef.current = 0; // 整批重新做入场动画
        armedRef.current = true;
        setArticles(next);
        setFeedTotal(result.total);
        setResults(null);
        const totalPagesOf = Math.ceil(result.total / result.size);
        setNextPage(result.page + 1 <= totalPagesOf ? result.page + 1 : null);
      } catch {
        if (filterSeqRef.current !== seq) {
          return;
        }
        setError("按标签筛选失败，请稍后重试。");
      } finally {
        if (filterSeqRef.current === seq) {
          setFiltering(false);
        }
      }
    },
    [initialArticles, initialPage, initialTotalPages, size, total],
  );

  const runSearch = useCallback(async (raw: string) => {
    const kw = raw.trim();
    if (timerRef.current) {
      clearTimeout(timerRef.current);
      timerRef.current = null;
    }
    // 作废在途的按标签拉取，两路响应互不污染
    filterSeqRef.current += 1;
    const searchKey = `${kw}|${tagIdsRef.current.join(",")}`;
    if (!kw) {
      lastSearchRef.current = "";
      lastKwRef.current = "";
      searchSeqRef.current += 1;
      setResults(null);
      setSearchError(null);
      setSearching(false);
      // 清空检索：按当前选签回到对应默认流（无选签时直接复位 SSR 初始数据，不发请求）。
      void refetchDefault([...tagIdsRef.current]);
      return;
    }
    if (searchKey === lastSearchRef.current) {
      return;
    }
    lastSearchRef.current = searchKey;
    lastKwRef.current = kw;
    const seq = ++searchSeqRef.current;
    setSearching(true);
    try {
      const page = await fetchContentPage({
        page: 1,
        size: 50,
        keyword: kw,
        search: true,
        scope: "public",
        ...(tagIdsRef.current.length ? { tagIds: tagIdsRef.current } : {}),
      });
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
  }, [refetchDefault]);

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

  // 标签云切换（唯一入口）：由 selectedTagIds 变化联动检索/默认流。
  const handleTagToggle = useCallback((tagId: string) => {
    setSelectedTagIds((prev) =>
      prev.includes(tagId) ? prev.filter((id) => id !== tagId) : [...prev, tagId],
    );
  }, []);
  const handleTagClear = useCallback(() => setSelectedTagIds([]), []);

  // 跳过 mount（SSR 初始数据已就位），其后每次选签变化重拉对应视图。
  useEffect(() => {
    if (firstRunRef.current) {
      firstRunRef.current = false;
      return;
    }
    if (query.trim()) {
      void runSearch(query);
    } else {
      void refetchDefault(selectedTagIds);
    }
    // 主动依赖：选签即触发（query/refetch 变化不重复触发）
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedTagIds]);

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
        ...(tagIdsRef.current.length ? { tagIds: tagIdsRef.current } : {}),
      });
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

  const hasTagsColumn = pills.length > 0;
  // 头条 = 默认流第一条（单列大卡）；其余保持单列信息流。
  const [featuredPost, ...restPosts] = articles;

  return (
    <div
      className={
        hasTagsColumn
          ? "grid grid-cols-1 items-start gap-x-8 gap-y-10 py-12 lg:grid-cols-12"
          : "grid grid-cols-1 items-start py-12"
      }
    >
      <section
        ref={feedRef}
        className={cn("flex flex-col gap-1", hasTagsColumn && "order-2 lg:order-none lg:col-span-8")}
      >
      {/* 筛选状态条：当前视图 + 激活标签 chips（可点移除）+ 计数 + 重置 */}
      <div className="mb-4 flex flex-wrap items-center gap-x-3 gap-y-2 rounded-2xl border border-border/60 bg-muted/40 px-4 py-3 backdrop-blur-sm">
        <span className="flex items-center gap-2 text-sm text-muted-foreground">
          {results === null && selectedTagIds.length > 0 ? (
            <span className="relative flex size-2">
              <span className="absolute inline-flex h-full w-full rounded-full bg-primary opacity-60 motion-safe:animate-ping" />
              <span className="relative inline-flex size-2 rounded-full bg-primary" />
            </span>
          ) : (
            <ArrowRight className="size-4" />
          )}
          {results !== null ? "检索结果" : selectedTagIds.length > 0 ? "标签筛选" : "最新文章"}
        </span>
        {selectedTagIds.length > 0 && (
          <span className="flex flex-wrap gap-1.5">
            {selectedTagIds.map((id) => (
              <button
                key={id}
                type="button"
                aria-label={`移除标签 ${pillMap.get(id)?.name ?? id}`}
                onClick={() => handleTagToggle(id)}
                className="inline-flex items-center gap-1 rounded-full border border-primary/40 bg-primary/10 px-2.5 py-0.5 text-xs text-primary transition-colors hover:bg-primary/20"
              >
                {pillMap.get(id)?.name ?? id}
                <X className="size-3" />
              </button>
            ))}
          </span>
        )}
        <span className="text-sm text-muted-foreground">
          {results !== null ? `共 ${resultTotal} 篇命中` : `共 ${feedTotal} 篇`}
        </span>
        {(filtering || searching) && (
          <Loader2 className="size-4 shrink-0 animate-spin text-muted-foreground" />
        )}
        {selectedTagIds.length > 0 && (
          <button
            type="button"
            onClick={handleTagClear}
            className="ml-auto inline-flex items-center gap-1 rounded-full border border-border/60 px-2.5 py-0.5 text-xs text-muted-foreground transition-colors hover:border-primary/40 hover:text-primary"
          >
            <RotateCcw className="size-3" />
            重置
          </button>
        )}
      </div>

      {error && nextPage !== null && (
        <p className="mb-2 text-sm text-destructive" role="alert">
          {error}
        </p>
      )}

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
              <p>没有找到与「{lastKwRef.current}」相关的已发布文章</p>
            </div>
          ) : (
            <>
              <p className="mb-4 text-sm text-muted-foreground">
                「{lastKwRef.current}」· 共 {resultTotal} 篇命中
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
          {featuredPost && <FeedCard post={featuredPost} featured />}
          {restPosts.map((post) => (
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
              已显示全部 {Math.max(articles.length, feedTotal)} 篇文章
              {error && <p className="mt-2 text-destructive">{error}</p>}
            </div>
          )}
        </div>
      )}

      </section>

      {hasTagsColumn && (
        <aside
          aria-label="首页侧边栏"
          className={cn(hasTagsColumn && "order-1 lg:order-none lg:col-span-4 lg:sticky lg:top-6")}
        >
          <HomeTagCloud
            pills={pills}
            activeTagIds={selectedTagIds}
            onToggle={handleTagToggle}
            onClear={handleTagClear}
          />
        </aside>
      )}
    </div>
  );
}
