import Link from "next/link";
import { ArrowRight, CalendarDays, Clock } from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import { BlogShell } from "@/components/blog-shell";
import { fetchContentPage } from "@/lib/content-api";
import type { Content } from "@workspace/domains-content/domain";

export default async function HomePage() {
  const result = await fetchContentPage({ page: 1, size: 10 });

  const posts = result.records
    .filter((c) => c.status === "PUBLISHED")
    .map((content: Content) => ({
      slug: content.id,
      title: content.title,
      summary: content.summary,
      date: content.createdAt,
      tags: content.tags?.map((t) => t.name) ?? [],
      readingMinutes: Math.ceil((content.body?.length ?? 0) / 200),
    }));

  return (
    <BlogShell>
      <div className="min-h-full bg-background text-foreground">
        <div className="mx-auto w-full max-w-3xl px-6 pb-24">
          <section className="flex flex-col gap-5 border-b border-border/70 py-16">
            <div className="flex flex-col gap-2">
              <span className="text-xs font-medium uppercase tracking-[0.18em] text-primary">
                内容中心
              </span>
              <h1 className="text-4xl font-semibold tracking-[-0.03em] text-foreground sm:text-5xl">
                精选文章
              </h1>
            </div>
            <p className="max-w-xl text-base leading-7 text-muted-foreground">
              查看系统内容，了解最新动态与实践。
            </p>
          </section>

          {posts.length === 0 ? (
            <div className="py-12 text-center">
              <p className="text-muted-foreground">暂无已发布文章。</p>
            </div>
          ) : (
            <section className="flex flex-col gap-1 py-12">
              <div className="mb-4 flex items-center gap-2 text-sm text-muted-foreground">
                <ArrowRight className="size-4" />
                最新文章
              </div>

              {posts.map((post) => (
                <Link
                  key={post.slug}
                  href={`/contents/${post.slug}`}
                  className="group -mx-3 flex flex-col gap-2.5 rounded-2xl px-3 py-5 transition-colors hover:bg-muted/50"
                >
                  <div className="flex flex-wrap items-center gap-x-3 gap-y-1.5 text-xs text-muted-foreground">
                    <span className="inline-flex items-center gap-1.5">
                      <CalendarDays className="size-3.5" />
                      {new Date(post.date).toLocaleDateString("zh-CN", {
                        year: "numeric",
                        month: "long",
                        day: "numeric",
                      })}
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
                  <p className="text-sm leading-6 text-muted-foreground">{post.summary}</p>
                </Link>
              ))}
            </section>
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