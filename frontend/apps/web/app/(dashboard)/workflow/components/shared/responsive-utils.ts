"use client";

import * as React from "react";

// ==================== Hook: 媒体查询 ====================

export function useMediaQuery(query: string): boolean {
  const [matches, setMatches] = React.useState(false);

  React.useEffect(() => {
    const media = window.matchMedia(query);
    setMatches(media.matches);

    const listener = (e: MediaQueryListEvent) => setMatches(e.matches);
    media.addEventListener("change", listener);
    return () => media.removeEventListener("change", listener);
  }, [query]);

  return matches;
}

// ==================== Hook: 常用断点 ====================

export function useBreakpoint() {
  const isMobile = useMediaQuery("(max-width: 640px)");
  const isTablet = useMediaQuery("(max-width: 768px)");
  const isDesktop = useMediaQuery("(max-width: 1024px)");

  return {
    isMobile,
    isTablet,
    isDesktop,
    isLarge: !isDesktop,
  };
}

// ==================== 响应式类名工具 ====================

export function responsiveClassnames(
  mobile: string,
  tablet?: string,
  desktop?: string
): string {
  return [
    mobile,
    tablet && `sm:${tablet}`,
    desktop && `md:${desktop}`,
  ]
    .filter(Boolean)
    .join(" ");
}

// ==================== 响应式对话框尺寸 ====================

export const DIALOG_SIZES = {
  mobile: "w-[95vw] max-h-[90vh]",
  tablet: "w-[85vw] max-h-[85vh]",
  desktop: "w-[56rem] max-h-[85vh]",
} as const;

export function getDialogClassName(isMobile: boolean, isTablet: boolean): string {
  if (isMobile) return DIALOG_SIZES.mobile;
  if (isTablet) return DIALOG_SIZES.tablet;
  return DIALOG_SIZES.desktop;
}

// ==================== 响应式表格配置 ====================

export const TABLE_CONFIG = {
  mobile: {
    pageSize: 10,
    hideColumns: ["updatedAt", "nodeCount", "edgeCount"] as string[],
  },
  tablet: {
    pageSize: 15,
    hideColumns: ["nodeCount"] as string[],
  },
  desktop: {
    pageSize: 20,
    hideColumns: [] as string[],
  },
} as const;

export function getTableConfig(isMobile: boolean, isTablet: boolean) {
  if (isMobile) return TABLE_CONFIG.mobile;
  if (isTablet) return TABLE_CONFIG.tablet;
  return TABLE_CONFIG.desktop;
}
