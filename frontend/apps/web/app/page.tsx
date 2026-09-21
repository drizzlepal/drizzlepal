"use client";

import * as React from "react";
import Link from "next/link";
import { ArrowRight, CalendarDays, Clock } from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import { BlogShell } from "@/components/blog-shell";
import { BLOG_AUTHOR, getAllBlogPosts, formatBlogDate } from "@/lib/blog-data";

export default function HomePage() {
  const posts = React.useMemo(() => getAllBlogPosts(), []);

  return (
    <BlogShell>
      <div className="min-h-full bg-background text-foreground">
        <div className="mx-auto w-full max-w-3xl px-6 pb-24">
          <section className="flex flex-col gap-5 border-b border-border/70 py-16">
            <div className="flex flex-col gap-2">
              <span className="text-xs font-medium uppercase tracking-[0.18em] text-primary">
                Hi, I'm {BLOG_AUTHOR}
              </span>
              <h1 className="text-4xl font-semibold tracking-[-0.03em] text-foreground sm:text-5xl">
                记录工程实践、产品思考与日常随笔
              </h1>
            </div>
            <p className="max-w-xl text-base leading-7 text-muted-foreground">
              这里是我的个人博客。会写一些折腾过程中的心得，偶尔也聊聊代码以外的想法。
            </p>
          </section>

          <section className="flex flex-col gap-1 py-12">
            <div className="mb-4 flex items-center gap-2 text-sm text-muted-foreground">
              <ArrowRight className="size-4" />
              最新文章
            </div>

            {posts.map((post) => (
              <Link
                key={post.slug}
                href={`/blog/${post.slug}`}
                className="group -mx-3 flex flex-col gap-2.5 rounded-2xl px-3 py-5 transition-colors hover:bg-muted/50"
              >
                <div className="flex flex-wrap items-center gap-x-3 gap-y-1.5 text-xs text-muted-foreground">
                  <span className="inline-flex items-center gap-1.5">
                    <CalendarDays className="size-3.5" />
                    {formatBlogDate(post.date)}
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
        </div>

        <footer className="border-t border-border/70 py-8">
          <div className="mx-auto w-full max-w-3xl px-6 text-xs text-muted-foreground">
            © {new Date().getFullYear()} {BLOG_AUTHOR} · DrizzlePal
          </div>
        </footer>
      </div>
    </BlogShell>
  );
}