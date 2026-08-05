"use client";

import Link from "next/link";
import { Boxes } from "lucide-react";
import { ThemeToggle } from "@workspace/ui/components/theme-toggle";

export function DocsHeader() {
  return (
    <header className="flex h-14 shrink-0 items-center justify-between border-b border-border px-4">
      <Link href="/" className="flex items-center gap-2 text-sm font-semibold text-foreground">
        <Boxes className="size-4 text-primary" />
        @workspace/ui 组件文档
      </Link>
      <ThemeToggle className="flex size-8 items-center justify-center rounded-md text-muted-foreground transition-colors hover:bg-muted hover:text-foreground" />
    </header>
  );
}
