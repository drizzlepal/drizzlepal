"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@workspace/ui/lib/utils";
import {
  businessComponents,
  docCategories,
  docsRegistry,
  getDocBySlug,
  uiComponents,
  type DocEntry,
} from "@/lib/registry";

export function DocsSidebar() {
  const pathname = usePathname();

  const currentDoc = pathname === "/" ? undefined : getDocBySlug(pathname.slice(1));
  const visibleDocs: DocEntry[] =
    pathname === "/business-components" ||
    (currentDoc && currentDoc.path.startsWith("packages/business-ui/"))
      ? businessComponents
      : pathname === "/ui-components" ||
          (currentDoc && currentDoc.path.startsWith("packages/ui/"))
        ? uiComponents
        : docsRegistry;

  return (
    <aside className="flex h-full w-60 flex-col border-r border-border bg-background">
      <div className="flex-1 overflow-y-auto px-3 py-4">
        <nav className="flex flex-col gap-5">
          <Link
            href="/"
            className={cn(
              "rounded-md px-2.5 py-1.5 text-sm font-medium transition-colors",
              pathname === "/"
                ? "bg-muted text-foreground"
                : "text-muted-foreground hover:text-foreground"
            )}
          >
            组件总览
          </Link>

          {docCategories.map((category) => {
            const docs = visibleDocs.filter((doc) => doc.category === category);
            if (docs.length === 0) return null;
            return (
              <div key={category}>
                <div className="mb-1.5 px-2.5 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground/70">
                  {category}
                </div>
                <div className="flex flex-col gap-0.5">
                  {docs.map((doc) => {
                    const href = `/${doc.slug}`;
                    const active = pathname === href;
                    return (
                      <Link
                        key={doc.slug}
                        href={href}
                        className={cn(
                          "rounded-md px-2.5 py-1.5 text-sm transition-colors",
                          active
                            ? "bg-muted font-medium text-foreground"
                            : "text-muted-foreground hover:bg-muted/60 hover:text-foreground"
                        )}
                      >
                        {doc.name}
                      </Link>
                    );
                  })}
                </div>
              </div>
            );
          })}
        </nav>
      </div>
    </aside>
  );
}
