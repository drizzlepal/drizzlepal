"use client";

import * as React from "react";
import { usePathname } from "next/navigation";
import { animateIfAllowed } from "@workspace/ui/lib/motion";

const ROUTE_ORDER: Array<[string, number]> = [
  ["/auth/users", 0],
  ["/auth/roles", 1],
  ["/auth/permissions", 2],
  ["/auth/resources", 3],
  ["/schedules", 4],
  ["/contents", 5],
  ["/resumes", 7],
  ["/tags", 6],
];

function routeOrder(pathname: string): number {
  const exact = ROUTE_ORDER.find(([path]) => pathname === path);
  if (exact) return exact[1];
  if (pathname.startsWith("/auth")) return 0;
  if (pathname.startsWith("/schedules")) return 4;
  if (pathname.startsWith("/contents")) return 5;
  if (pathname.startsWith("/tags")) return 6;
  return 3;
}

let lastPathname: string | null = null;

export function PageTransition({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const containerRef = React.useRef<HTMLDivElement>(null);

  React.useEffect(() => {
    const container = containerRef.current;
    if (!container) return;

    const previous = lastPathname;
    lastPathname = pathname;

    if (previous === null || previous === pathname) return;

    const rootFontSize =
      Number.parseFloat(window.getComputedStyle(document.documentElement).fontSize) || 16;
    const direction = routeOrder(pathname) >= routeOrder(previous) ? 1 : -1;
    const offset = direction * rootFontSize * 1.5;

    animateIfAllowed(container, {
      opacity: [0, 1],
      translateX: [offset, 0],
      duration: 300,
      ease: "out(3)",
    });
  }, [pathname]);

  return (
    <div ref={containerRef} className="h-full">
      {children}
    </div>
  );
}
