import Link from "next/link";
import { notFound } from "next/navigation";
import { CalendarDays, Clock } from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import { CodeHighlighter } from "@workspace/ui/components/code-highlighter";
import { BlogMarkdown } from "./blog-markdown";
import { BlogShell } from "@/components/blog-shell";
import { BLOG_AUTHOR, formatBlogDate, getAllBlogPosts, getBlogPostBySlug } from "@/lib/data/blog-data";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;

interface BlogPostPageProps {
  params: Promise<{ slug: string }>;
}

export function generateStaticParams() {
  // Static sample posts live in lib/blog-data.ts.
  return getAllBlogPosts().map((post) => ({ slug: post.slug }));
}

export async function generateMetadata({ params }: BlogPostPageProps) {
  const { slug } = await params;
  const post = getBlogPostBySlug(slug);
  if (!post) return {};
  return { title: `${post.title} · ${BLOG_AUTHOR} 的博客`, description: post.summary };
}

export default async function BlogPostPage({ params }: BlogPostPageProps) {
  const { slug } = await params;
  const post = getBlogPostBySlug(slug);
  if (!post) {
    notFound();
  }

  const showPost = post!;

  return (
    <BlogShell>
      <div className="min-h-full bg-background text-foreground">
        <div className="mx-auto w-full max-w-3xl px-6 py-12">
          <article className="flex flex-col gap-6">
            <header className="flex flex-col gap-4">
              <div className="flex flex-wrap items-center gap-x-3 gap-y-1.5 text-xs text-muted-foreground">
                <span className="inline-flex items-center gap-1.5">
                  <CalendarDays className="size-3.5" />
                  {formatBlogDate(showPost.date)}
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <Clock className="size-3.5" />
                  {showPost.readingMinutes} 分钟阅读
                </span>
                <span className="flex flex-wrap gap-1.5">
                  {showPost.tags.map((tag) => (
                    <Badge key={tag} variant="secondary">
                      {tag}
                    </Badge>
                  ))}
                </span>
              </div>

              <h1 className="text-3xl font-semibold tracking-[-0.03em] sm:text-4xl">
                {showPost.title}
              </h1>
              <p className="text-base leading-7 text-muted-foreground">{showPost.summary}</p>
            </header>

            <div className="border-t border-border/70 pt-8">
              <BlogMarkdown value={showPost.body} />
            </div>
            <CodeHighlighter />
          </article>

          <div className="mt-14">
            <Link
              href="/"
              className="text-sm text-muted-foreground transition-colors hover:text-foreground"
            >
              ← 返回首页
            </Link>
          </div>
        </div>
      </div>
    </BlogShell>
  );
}