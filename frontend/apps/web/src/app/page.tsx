import { Suspense } from "react";
import { Search, SearchX, X } from "lucide-react";
import { BlogShell } from "@/components/blog-shell";
// 首页 SSR 直接用服务端 API（serverFetch 直连后端网关），不走 BFF HTTP 回环：
// 公网爬虫（Meta/Google/GPTBot）会反复触发本页的 PPR 动态段渲染，若走 BFF
// 回环（http://<host>/api/bff/... 会绕公网一圈回来），每次爬取都会产生
// 两条 BFF 请求日志且额外增加一整跳延迟。直连后端既消除日志噪音，也更快。
import { fetchContentPage } from "@/lib/server/api/domains/content-api";
import { isPublished, toArticleCard, toTagPills } from "@/lib/models/article-card";
import { FeedCard } from "@/app/components/feed-card";
import { FeedLoadMore } from "@/app/components/feed-load-more";
import { ScrollReveal } from "@/components/scroll-reveal";
import { HomeSortSelect } from "@/app/components/home-sort-select";
import { HomeTagCloud } from "@/app/components/home-tag-cloud";
import { WeatherWidget } from "@/app/components/weather-widget";
import { HomeStateTracker } from "@/app/components/home-state";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;

const PAGE_SIZE = 10;
/** 检索命中上限：首页只做「够用」的检索，翻页交给信息流。 */
const SEARCH_SIZE = 50;

/** 首页内容查询简单内存缓存 1 分钟：避免外部探测/爬虫反复访问首页时重复打后端 BFF。 */
const homePageCache = new Map<string, { data: Awaited<ReturnType<typeof fetchContentPage>>; expiry: number }>();

async function getCachedContentPage(query: Parameters<typeof fetchContentPage>[0]) {
  const key = JSON.stringify(query);
  const now = Date.now();
  const cached = homePageCache.get(key);
  if (cached && cached.expiry > now) return cached.data;

  const data = await fetchContentPage(query);
  homePageCache.set(key, { data, expiry: now + 60 * 1000 });
  return data;
}

type ContentPage = Awaited<ReturnType<typeof fetchContentPage>>;

function mapArticles(records: ContentPage["records"]) {
  return records.filter(isPublished).map(toArticleCard);
}

/** 解析 ?tags=a,b：空值与重复项都过滤掉。 */
function parseTagIds(raw: string | string[] | undefined): string[] {
  const value = Array.isArray(raw) ? raw.join(",") : (raw ?? "");
  return Array.from(
    new Set(
      value
        .split(",")
        .map((item) => item.trim())
        .filter(Boolean),
    ),
  );
}

/** 解析 ?q=。 */
function parseKeyword(raw: string | string[] | undefined): string {
  return (Array.isArray(raw) ? raw[0] : raw)?.trim() ?? "";
}

/** 解析 ?sort=：HEAT 缺省；LATEST/FEYNMAN 需显式传入（FEYNMAN 未登录时后端回退热度）。 */
function parseSort(raw: string | string[] | undefined): "HEAT" | "LATEST" | "FEYNMAN" {
  const value = (Array.isArray(raw) ? raw[0] : raw)?.trim().toUpperCase() ?? "";
  return value === "LATEST" || value === "FEYNMAN" ? value : "HEAT";
}

export default async function HomePage({
  searchParams,
}: {
  // Next 16：searchParams 是 Promise
  searchParams: Promise<Record<string, string | string[] | undefined>>;
}) {
  const params = await searchParams;
  const keyword = parseKeyword(params.q);
  const tagIds = parseTagIds(params.tags);
  const sort = parseSort(params.sort);
  const searching = keyword.length > 0;

  // 标签云按全站公开口径聚合：withBody=false 只做投影，不序列化正文（100 条约 108KB）。
  const tagSourcePromise = getCachedContentPage({
    page: 1,
    size: 100,
    scope: "public",
    withBody: false,
  }).catch(() => null);

  const resultPromise = getCachedContentPage(
    searching
      ? {
          page: 1,
          size: SEARCH_SIZE,
          keyword,
          search: true,
          scope: "public",
          ...(tagIds.length ? { tagIds } : {}),
        }
      : {
          page: 1,
          size: PAGE_SIZE,
          scope: "public",
          ...(tagIds.length ? { tagIds } : {}),
          ...(sort !== "HEAT" ? { sort } : {}),
        },
  ).catch(() => null);

  const [result] = await Promise.all([resultPromise]);
  if (!result) {
    return null;
  }
  const articles = mapArticles(result.records);
  const [featuredPost, ...restPosts] = articles;
  const hasMore = !searching && result.page * result.size < result.total;

  // 首页规范化查询串：供 HomeStateTracker 在隐藏时快照、BackToHomeLink 带参回跳。
  const homeSearchParams = new URLSearchParams();
  if (keyword) homeSearchParams.set("q", keyword);
  if (tagIds.length) homeSearchParams.set("tags", tagIds.join(","));
  if (sort !== "HEAT") homeSearchParams.set("sort", sort);
  const homeSearch = homeSearchParams.toString();

  return (
    <BlogShell>
      {/* 状态保持：Activity 保活只留组件状态，html 级滚动位置与查询串筛选
          由 HomeStateTracker 在隐藏时快照 sessionStorage，返回时恢复。 */}
      <HomeStateTracker storageKey={`home:${homeSearch || "default"}`} homeSearch={homeSearch} />
      <div className="min-h-full bg-background text-foreground">
        <div className="mx-auto w-full max-w-7xl px-6 pb-24">
          <section className="flex flex-col gap-2 border-b border-border/70 py-6">
            <div className="flex flex-col gap-1.5 motion-safe:animate-in motion-safe:fade-in-0 motion-safe:slide-in-from-bottom-2 motion-safe:duration-500">
              <span className="text-xs font-medium uppercase tracking-[0.18em] text-primary">
                内容中心
              </span>
              <h1 className="text-xl font-semibold tracking-[-0.03em] text-foreground md:text-2xl">
                精选文章
              </h1>
            </div>
            <p className="max-w-xl text-base leading-7 text-muted-foreground motion-safe:animate-in motion-safe:fade-in-0 motion-safe:slide-in-from-bottom-4 motion-safe:duration-700 motion-safe:delay-150">
              查看系统内容，了解最新动态与实践。
            </p>
          </section>

          {/* 天气卡片：放在标题下方、内容流上方 */}
          {/* 移至侧边栏标签云下方 */}

          <div className="grid grid-cols-1 items-start gap-x-8 gap-y-10 py-12 lg:grid-cols-12">
            <section
              className={
                searching || tagIds.length > 0
                  ? "order-2 flex flex-col gap-1 lg:order-none lg:col-span-8"
                  : "order-2 flex flex-col gap-1 lg:order-none lg:col-span-8"
              }
            >
              <HomeSearchBar
                keyword={keyword}
                tagIds={tagIds}
                searching={searching}
              />

              {!searching && (
                <Suspense fallback={null}>
                  <HomeSortSelect />
                </Suspense>
              )}

              {searching ? (
                articles.length === 0 ? (
                  <div className="flex flex-col items-center gap-2 py-16 text-center text-sm text-muted-foreground">
                    <SearchX className="size-8 text-muted-foreground/60" />
                    <p>没有找到与「{keyword}」相关的已发布文章</p>
                  </div>
                ) : (
                  <>
                    <p className="mb-4 text-sm text-muted-foreground">
                      「{keyword}」· 共 {result.total} 篇命中
                    </p>
                    <ScrollReveal
                      selector="[data-feed-reveal]"
                      className="flex flex-col gap-1"
                    >
                      {articles.map((post) => (
                        <FeedCard key={post.slug} post={post} />
                      ))}
                    </ScrollReveal>
                  </>
                )
              ) : articles.length === 0 ? (
                <div className="py-12 text-center">
                  <p className="text-muted-foreground">
                    {tagIds.length > 0
                      ? "该标签下暂无已发布文章。"
                      : "暂无已发布文章。"}
                  </p>
                </div>
              ) : (
                <ScrollReveal
                  selector="[data-feed-reveal]"
                  className="flex flex-col gap-1"
                >
                  {featuredPost && <FeedCard post={featuredPost} featured />}
                  {restPosts.map((post) => (
                    <FeedCard key={post.slug} post={post} />
                  ))}
                  {hasMore ? (
                    <FeedLoadMore
                      initialPage={result.page}
                      initialCount={articles.length}
                      size={result.size}
                      total={result.total}
                      tagIds={tagIds}
                      sort={sort}
                    />
                  ) : (
                    <div className="py-8 text-center text-sm text-muted-foreground">
                      已显示全部 {articles.length} 篇文章
                    </div>
                  )}
                </ScrollReveal>
              )}
            </section>

            {/* 标签云单独流式：它要等全站公开口径聚合，但绝不能拖住上面的信息流（LCP） */}
            <aside
              aria-label="首页侧边栏"
              className="order-1 lg:order-none lg:col-span-4 lg:sticky lg:top-24 z-20"
            >
              {/* 天气卡片：标签云上方 */}
              <WeatherWidget defaultCity="北京" className="mb-4" />
              <Suspense fallback={<TagCloudSkeleton />}>
                <TagCloudAside
                  tagSourcePromise={tagSourcePromise}
                  tagIds={tagIds}
                  keyword={keyword}
                />
              </Suspense>
            </aside>
          </div>
        </div>
      </div>
    </BlogShell>
  );
}

/** 全文检索条：原生 GET 表单，提交即导航到 /?q=…，不需要客户端状态。 */
function HomeSearchBar({
  keyword,
  tagIds,
  searching,
}: {
  keyword: string;
  tagIds: string[];
  searching: boolean;
}) {
  return (
    <form
      action="/"
      method="get"
      className="mb-2 flex items-center gap-2.5 rounded-2xl border border-border/70 bg-muted/40 px-6 py-3 transition-colors focus-within:border-primary/40 focus-within:bg-background"
    >
      <Search className="size-4 shrink-0 text-muted-foreground" />
      <label htmlFor="home-article-search" className="sr-only">
        全文检索文章
      </label>
      <input
        id="home-article-search"
        name="q"
        defaultValue={keyword}
        placeholder="搜索文章标题、摘要与正文…"
        className="w-full bg-transparent text-sm text-foreground outline-none placeholder:text-muted-foreground"
      />
      {tagIds.length > 0 && (
        <input type="hidden" name="tags" value={tagIds.join(",")} />
      )}
      <button
        type="submit"
        className="rounded-full p-2 text-primary transition-colors hover:bg-primary/10"
        title="搜索文章"
        aria-label="搜索文章"
      >
        <Search className="size-4" />
      </button>
      {searching && (
        <a
          href={tagIds.length ? `/?tags=${tagIds.join(",")}` : "/"}
          aria-label="清空检索输入"
          title="清空检索输入"
          className="rounded-full p-0.5 text-muted-foreground transition-colors hover:bg-muted/80 hover:text-foreground"
        >
          <X className="size-4" />
        </a>
      )}
    </form>
  );
}

/**
 * 标签云（流式）：只在这里等「全站公开口径一页」的聚合结果。
 * 放在 <Suspense> 内单独流出，信息流（LCP 元素所在的卡片）不等它。
 */
async function TagCloudAside({
  tagSourcePromise,
  tagIds,
  keyword,
}: {
  tagSourcePromise: Promise<ContentPage | null>;
  tagIds: string[];
  keyword: string;
}) {
  const tagSource = await tagSourcePromise;
  const pills = toTagPills(tagSource?.records ?? []);
  if (pills.length === 0) {
    return null;
  }
  return <HomeTagCloud pills={pills} activeTagIds={tagIds} query={keyword} />;
}

/** 标签云骨架：与最终面板同尺寸，避免流式替换时挤压信息流。 */
function TagCloudSkeleton() {
  return (
    <div className="flex flex-col gap-3 rounded-2xl border border-border/60 bg-muted/50 p-4">
      <div className="h-5 w-24 rounded bg-muted/60" />
      {Array.from({ length: 5 }).map((_, index) => (
        <div key={index} className="h-6 rounded-full bg-muted/40" />
      ))}
    </div>
  );
}
