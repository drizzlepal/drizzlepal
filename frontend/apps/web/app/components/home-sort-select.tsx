"use client";

// 首页内容排序选择器。「费曼学习法」仅对登录用户展示：
// 优先展示你还没读过或读得少、但内容丰富的文章（标签多 = 概念多），已读多的排后面。
// 后端 sort=FEYNMAN；未登录访问该参数时后端自动回退热度排序，这里直接隐藏入口。

import * as React from "react";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { ArrowDownWideNarrow } from "lucide-react";
import { useAuth } from "@/components/auth-context";
import { cn } from "@workspace/ui/lib/utils";

const SORT_OPTIONS = [
  { value: "HEAT", label: "热门" },
  { value: "LATEST", label: "最新" },
  { value: "FEYNMAN", label: "费曼学习法" },
] as const;

type SortValue = (typeof SORT_OPTIONS)[number]["value"];

/** 解析地址栏 ?sort=，未识别的值回退热门。 */
function normalizeSort(raw: string | null): SortValue {
  const value = (raw ?? "").trim().toUpperCase();
  return SORT_OPTIONS.some((option) => option.value === value) ? (value as SortValue) : "HEAT";
}

export function HomeSortSelect() {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const { user, hydrated } = useAuth();
  // 未登录时 /api/session/info 会返回「匿名访客」主体（anonymous=true），
  // 不能只判断 user 是否存在，否则匿名访客也会看到仅登录可用的费曼学习法。
  const isAuthenticated = Boolean(user && !user.anonymous);

  const rawSort = normalizeSort(searchParams.get("sort"));
  // 未登录时仍要正常响应「热门/最新」切换，仅把仅登录可用的 FEYNMAN 归一为热门。
  const active: SortValue =
    !isAuthenticated && rawSort === "FEYNMAN" ? "HEAT" : rawSort;
  const options = isAuthenticated
    ? SORT_OPTIONS
    : SORT_OPTIONS.filter((option) => option.value !== "FEYNMAN");

  // 未登录时若地址栏残留 ?sort=FEYNMAN（例如退出登录前的链接/历史），
  // 自动清除该参数，避免排序栏没有选中项。
  React.useEffect(() => {
    if (!hydrated || isAuthenticated) return;
    if (normalizeSort(searchParams.get("sort")) !== "FEYNMAN") return;
    const params = new URLSearchParams(searchParams.toString());
    params.delete("sort");
    const query = params.toString();
    router.replace(query ? `${pathname}?${query}` : pathname, { scroll: false });
  }, [hydrated, isAuthenticated, pathname, router, searchParams]);

  const select = React.useCallback(
    (value: SortValue) => {
      const params = new URLSearchParams(searchParams.toString());
      if (value === "HEAT") {
        params.delete("sort");
      } else {
        params.set("sort", value);
      }
      const query = params.toString();
      router.replace(query ? `${pathname}?${query}` : pathname, { scroll: false });
    },
    [pathname, router, searchParams],
  );

  return (
    <div className="mb-2 flex items-center gap-1.5 rounded-2xl border border-border/70 bg-muted/40 px-4 py-2 text-sm">
      <ArrowDownWideNarrow className="size-4 shrink-0 text-muted-foreground" />
      {options.map((option) => (
        <button
          key={option.value}
          type="button"
          onClick={() => select(option.value)}
          className={cn(
            "rounded-full px-3 py-1 transition-colors",
            active === option.value
              ? "bg-primary/10 font-medium text-primary"
              : "text-muted-foreground hover:text-foreground",
          )}
        >
          {option.label}
        </button>
      ))}
      {isAuthenticated && active === "FEYNMAN" && (
        <span className="ml-1 text-xs text-muted-foreground">你没读过或读得少的排前面，标签丰富的优先</span>
      )}
    </div>
  );
}
