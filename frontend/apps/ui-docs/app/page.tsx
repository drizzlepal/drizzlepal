import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { DocsSidebar } from "@/components/docs-sidebar";
import { docCategories, docsRegistry } from "@/lib/registry";

export default function OverviewPage() {
  return (
    <div className="flex min-h-0 flex-1">
      <DocsSidebar />
      <main className="flex-1 overflow-y-auto p-8">
        <div className="mx-auto max-w-3xl">
          <h1 className="text-2xl font-bold text-foreground">组件总览</h1>
          <p className="mt-2 text-sm text-muted-foreground">
            @workspace/ui 共享组件库的接口文档。每个页面包含 MDX 说明、属性表格与可实时编辑预览的示例。
          </p>

          {docCategories.map((category) => {
            const docs = docsRegistry.filter((doc) => doc.category === category);
            if (docs.length === 0) return null;
            return (
              <section key={category} className="mt-8">
                <h2 className="text-sm font-semibold uppercase tracking-wider text-muted-foreground">
                  {category}
                </h2>
                <div className="mt-3 grid gap-3 sm:grid-cols-2">
                  {docs.map((doc) => (
                    <Link
                      key={doc.slug}
                      href={`/${doc.slug}`}
                      className="group rounded-xl border border-border bg-background p-4 transition-colors hover:border-ring hover:bg-muted/40"
                    >
                      <div className="flex items-center justify-between">
                        <span className="font-mono text-sm font-semibold text-foreground">
                          {doc.name}
                        </span>
                        <ArrowRight className="size-4 text-muted-foreground transition-transform group-hover:translate-x-0.5" />
                      </div>
                      <p className="mt-1.5 text-xs text-muted-foreground">{doc.description}</p>
                      <p className="mt-2.5 font-mono text-[10.5px] text-muted-foreground/70">
                        {doc.path}
                      </p>
                    </Link>
                  ))}
                </div>
              </section>
            );
          })}
        </div>
      </main>
    </div>
  );
}
