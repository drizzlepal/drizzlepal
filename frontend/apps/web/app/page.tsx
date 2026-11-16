import { BlogShell } from "@/components/blog-shell";
import { fetchContentPage } from "@/lib/content-api";
import { isPublished, toArticleCard, toTagPills } from "@/lib/article-card";
import { HomeArticleFeed } from "@/app/components/home-article-feed";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;

const PAGE_SIZE = 10;

export default async function HomePage() {
  const [result, tagSource] = await Promise.all([
    fetchContentPage({ page: 1, size: PAGE_SIZE, scope: "public" }),
    // 匿名可达的公开口径全量一页：首页侧边栏标签从内容自带 tags 聚合计数。
    fetchContentPage({ page: 1, size: 100, scope: "public" }).catch(() => null),
  ]);
  const pills = toTagPills(tagSource?.records ?? []);

  const initialArticles = result.records
    .filter(isPublished)
    .map(toArticleCard);

  return (
    <BlogShell>
      <div className="min-h-full bg-background text-foreground">
        <div className="mx-auto w-full max-w-7xl px-6 pb-24">
          <section className="flex flex-col gap-3 border-b border-border/70 py-8">
            <div className="flex flex-col gap-1.5 motion-safe:animate-in motion-safe:fade-in-0 motion-safe:slide-in-from-bottom-2 motion-safe:duration-500">
              <span className="text-xs font-medium uppercase tracking-[0.18em] text-primary">
                内容中心
              </span>
              <h1 className="text-3xl font-semibold tracking-[-0.03em] text-foreground sm:text-4xl">
                精选文章
              </h1>
            </div>
            <p className="max-w-xl text-base leading-7 text-muted-foreground motion-safe:animate-in motion-safe:fade-in-0 motion-safe:slide-in-from-bottom-4 motion-safe:duration-700 motion-safe:delay-150">
              查看系统内容，了解最新动态与实践。
            </p>
          </section>

          {initialArticles.length === 0 ? (
            <div className="py-12 text-center">
              <p className="text-muted-foreground">暂无已发布文章。</p>
            </div>
          ) : (
            <HomeArticleFeed
              initialArticles={initialArticles}
              initialPage={result.page}
              size={result.size}
              total={result.total}
              pills={pills}
            />
          )}

        </div>
      </div>
    </BlogShell>
  );
}
