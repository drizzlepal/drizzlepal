"use client";

// 首页侧边栏「标签云」：参照 DevPulse 参考稿的玻璃拟态面板 + 计数徽章 +
// 待机漂浮微动效。纯受控展示：筛选状态与请求全部由 HomeArticleFeed 状态机
// 持有，这里只回抛 toggle/clear（多选语义，与信息流 tagIds 查询直接对应）。

import { Flame, Hash, TrendingUp } from "lucide-react";
import type { TagPill } from "@/lib/article-card";
import { cn } from "@workspace/ui/lib/utils";

interface HomeTagCloudProps {
  pills: TagPill[];
  /** 当前选中的标签 id 集（多选）。 */
  activeTagIds: string[];
  onToggle: (tagId: string) => void;
  onClear: () => void;
}

export function HomeTagCloud({ pills, activeTagIds, onToggle, onClear }: HomeTagCloudProps) {
  const hero = pills[0];
  if (!hero) {
    return null;
  }
  const hasActive = activeTagIds.length > 0;

  return (
    <section
      aria-label="首页标签云"
      className="relative overflow-hidden rounded-2xl border border-border/60 bg-muted/50 p-5 shadow-xl shadow-black/20 backdrop-blur-md"
    >
      {/* 玻璃面板环境辉光 */}
      <div aria-hidden className="pointer-events-none absolute -right-10 -top-10 size-36 rounded-full bg-primary/10 blur-2xl" />
      <div aria-hidden className="pointer-events-none absolute -bottom-8 -left-8 size-28 rounded-full bg-secondary/10 blur-2xl" />

      {/* 头部：标题 + 去重标签总数 */}
      <div className="relative flex items-center justify-between border-b border-border/60 pb-3">
        <div className="flex items-center gap-2.5">
          <span className="flex size-8 items-center justify-center rounded-lg border border-primary/40 bg-primary/10 text-primary">
            <Hash className="size-4" />
          </span>
          <h2 className="text-base font-semibold tracking-[-0.015em] text-foreground">
            标签云
            <span className="ml-1.5 text-xs font-normal text-muted-foreground">Tag Cloud</span>
          </h2>
        </div>
        <span className="rounded-full border border-border/60 bg-muted/70 px-2 py-0.5 text-[0.625rem] font-semibold leading-3 text-primary">
          {pills.length} 标签
        </span>
      </div>

      {/* 云区：计数降序排列，首位为「最热」hero 等级，2-3 位中等，其余常态 */}
      <div className="relative flex min-h-40 flex-wrap items-center justify-center gap-2 p-3 py-4">
        {pills.map((pill, index) => {
          const active = activeTagIds.includes(pill.id);
          const rank = index === 0 ? "hero" : index <= 2 ? "mid" : "base";
          return (
            <button
              key={pill.id}
              type="button"
              aria-pressed={active}
              onClick={() => onToggle(pill.id)}
              className={cn(
                "group inline-flex items-center gap-1.5 rounded-full border transition-all duration-200",
                "hover:-translate-y-0.5 hover:border-primary/60 hover:shadow-lg hover:shadow-primary/20",
                rank === "hero" && "px-4 py-2 text-sm font-semibold",
                rank === "mid" && "px-3 py-1.5 text-xs font-medium",
                rank === "base" && "px-2.5 py-1 text-xs text-muted-foreground hover:text-foreground",
                active
                  ? "border-primary/70 bg-primary/15 text-foreground ring-1 ring-primary/60"
                  : "border-border/60 bg-muted/40",
              )}
            >
              {rank === "hero" && !active && (
                <span className="relative flex size-2">
                  <span className="absolute inline-flex h-full w-full rounded-full bg-primary opacity-75 motion-safe:animate-ping" />
                  <span className="relative inline-flex size-2 rounded-full bg-primary" />
                </span>
              )}
              {pill.color && (
                <span aria-hidden className="size-1.5 shrink-0 rounded-full" style={{ backgroundColor: pill.color }} />
              )}
              <span className={active ? "font-medium text-primary" : undefined}>{pill.name}</span>
              <span
                className={cn(
                  "rounded-full px-1.5 py-0.5 text-[0.625rem] leading-3",
                  active ? "bg-primary/20 text-primary" : "bg-card/70 text-muted-foreground",
                )}
              >
                {pill.count}
              </span>
            </button>
          );
        })}
      </div>

      {/* 底部：最热标签摘要 */}
      <div className="relative flex items-center justify-between border-t border-border/60 pt-3 text-xs text-muted-foreground">
        <span className="inline-flex items-center gap-1.5">
          {hasActive ? (
            <Flame className="size-3.5 text-primary" />
          ) : (
            <TrendingUp className="size-3.5 text-primary motion-safe:animate-pulse" />
          )}
          {hasActive ? (
            <>
              已选 <span className="font-medium text-foreground">{activeTagIds.length}</span> 个标签
            </>
          ) : (
            <>
              最热:{" "}
              <span className="font-medium text-primary">#{hero.name}</span>
              <span className="rounded bg-primary/10 px-1 py-0.5 text-[0.625rem] text-primary">
                {hero.count} 篇
              </span>
            </>
          )}
        </span>
        {hasActive ? (
          <button
            type="button"
            onClick={onClear}
            className="inline-flex items-center gap-0.5 rounded-full px-1.5 py-0.5 text-[0.625rem] text-muted-foreground transition-colors hover:bg-muted/70 hover:text-primary"
          >
            重置 <span aria-hidden>↺</span>
          </button>
        ) : (
          <span className="select-none text-[0.625rem]">点击标签筛选信息流</span>
        )}
      </div>
    </section>
  );
}
