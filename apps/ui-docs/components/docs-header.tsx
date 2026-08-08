"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Boxes } from "lucide-react";
import { cn } from "@workspace/ui/lib/utils";
import { ThemeToggle } from "@workspace/ui/components/theme-toggle";
import { getDocBySlug } from "@/lib/registry";

const menuItems = [
  { href: "/ui-components", label: "UI 基础组件" },
  { href: "/business-components", label: "业务组件" },
];

export function DocsHeader() {
  const pathname = usePathname();
  const currentDoc = pathname === "/" ? undefined : getDocBySlug(pathname.slice(1));
  const isBusiness =
    pathname === "/business-components" ||
    (currentDoc && currentDoc.path.startsWith("packages/business-ui/"));
  const isUi =
    pathname === "/ui-components" ||
    (currentDoc && currentDoc.path.startsWith("packages/ui/"));

  return (
    <header className="flex h-14 shrink-0 items-center justify-between border-b border-border px-4">
      <div className="flex items-center gap-4">
        <Link href="/" className="flex items-center gap-2 text-sm font-semibold text-foreground">
          <Boxes className="size-4 text-primary" />
          @workspace/ui 组件文档
        </Link>
        <nav className="flex items-center gap-1">
          {menuItems.map((item) => {
            const active =
              (item.href === "/ui-components" && isUi) ||
              (item.href === "/business-components" && isBusiness);
            return (
              <Link
                key={item.href}
                href={item.href}
                className={cn(
                  "rounded-md px-3 py-1.5 text-sm transition-colors",
                  active
                    ? "bg-muted font-medium text-foreground"
                    : "text-muted-foreground hover:text-foreground"
                )}
              >
                {item.label}
              </Link>
            );
          })}
        </nav>
      </div>
      <ThemeToggle className="flex size-8 items-center justify-center rounded-md text-muted-foreground transition-colors hover:bg-muted hover:text-foreground" />
    </header>
  );
}
