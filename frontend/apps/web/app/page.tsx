import { BlogShell } from "@/components/blog-shell";
import { fetchContentPage } from "@/lib/content-api";
import { isPublished, toArticleCard } from "@/lib/article-card";
import { HomeArticleFeed } from "@/app/components/home-article-feed";
import { HomeHeroShader } from "@/app/components/home-hero-shader";

const PAGE_SIZE = 10;

export default async function HomePage() {
  const result = await fetchContentPage({ page: 1, size: PAGE_SIZE });

  const initialArticles = result.records
    .filter(isPublished)
    .map(toArticleCard);

  return (
    <BlogShell>
      <div className="min-h-full bg-background text-foreground">
        <div className="mx-auto w-full max-w-3xl px-6 pb-24">
          <section className="relative flex flex-col gap-5 border-b border-border/70 overflow-hidden py-16">
            <HomeHeroShader />
            <div className="relative flex flex-col gap-2 motion-safe:animate-in motion-safe:fade-in-0 motion-safe:slide-in-from-bottom-4 motion-safe:duration-700">
              <span className="text-xs font-medium uppercase tracking-[0.18em] text-primary">
                内容中心
              </span>
              <h1 className="text-4xl font-semibold tracking-[-0.03em] text-foreground sm:text-5xl">
                精选文章
              </h1>
            </div>
            <p className="relative max-w-xl text-base leading-7 text-muted-foreground motion-safe:animate-in motion-safe:fade-in-0 motion-safe:slide-in-from-bottom-4 motion-safe:duration-700 motion-safe:delay-150">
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
            />
          )}

          <footer className="border-t border-border/70 py-8">
            <div className="mx-auto w-full max-w-3xl px-6 text-xs text-muted-foreground">
              © {new Date().getFullYear()} DrizzlePal
            </div>
          </footer>
        </div>
      </div>
    </BlogShell>
  );
}
