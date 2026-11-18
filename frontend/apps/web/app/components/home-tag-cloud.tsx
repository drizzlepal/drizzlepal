"use client";

// 首页侧边栏「标签云」：按热度分区块的横向循环滚动。
//
// 设计要点：
// 1. 热度 = 标签下文章的阅读量 + 文章数（算法在 lib/article-card.ts 的 toTagPills）；
// 2. 最多 5 个区块上下排布，越热越靠上（buildTagCloudBlocks 按排名连续切块）；
// 3. 每个区块内标签横向循环滚动，热度越高滚动越慢 —— 视觉上「最热的那行最从容」；
// 4. 鼠标悬停暂停滚动，系统开启「减少动态效果」时完全静止（可横向拖动查看）。
// 纯受控展示：筛选状态与请求全部由 HomeArticleFeed 状态机持有，这里只回抛
// toggle/clear（多选语义，与信息流 tagIds 查询直接对应）。

import * as React from "react";
import { Flame, Hash, TrendingUp } from "lucide-react";
import {
  buildTagCloudBlocks,
  type TagPill,
} from "@/lib/article-card";
import { cn } from "@workspace/ui/lib/utils";

interface HomeTagCloudProps {
  pills: TagPill[];
  /** 当前选中的标签 id 集（多选）。 */
  activeTagIds: string[];
  onToggle: (tagId: string) => void;
  onClear: () => void;
}

/**
 * 各区块滚动一圈的秒数：索引 0（最热）最慢，往后逐块加快。
 * 数值即「一圈耗时」，越大越慢。
 */
const BLOCK_DURATIONS_SECONDS = [88, 72, 56, 42, 30];

/**
 * 单个副本内标签的重复次数。
 *
 * <p>
 * 复制的目的是让一行即使只有 2~3 个标签也能铺满可视宽度——
 * 动画按 -50% 位移，容器内始终是两个等宽副本首尾相接，因此不会出现空白跳变。
 * </p>
 */
function repeatsPerCopy(tagCount: number): number {
  return Math.max(1, Math.ceil(10 / Math.max(1, tagCount)));
}

export function HomeTagCloud({ pills, activeTagIds, onToggle, onClear }: HomeTagCloudProps) {
  const sectionRef = React.useRef<HTMLElement>(null);
  useMarqueeFallback(sectionRef);
  const blocks = buildTagCloudBlocks(pills);
  const hero = pills[0];
  if (!hero || blocks.length === 0) {
    return null;
  }
  const hasActive = activeTagIds.length > 0;

  return (
    <section
      ref={sectionRef}
      aria-label="首页标签云"
      className="relative overflow-hidden rounded-2xl border border-border/60 bg-muted/50 p-4 shadow-xl shadow-black/20 backdrop-blur-md"
    >
      {/* 玻璃面板环境辉光 */}
      <div aria-hidden className="pointer-events-none absolute -right-10 -top-10 size-36 rounded-full bg-primary/10 blur-2xl" />
      <div aria-hidden className="pointer-events-none absolute -bottom-8 -left-8 size-28 rounded-full bg-secondary/10 blur-2xl" />

      {/* 头部：标题 + 去重标签总数 */}
      <div className="relative flex items-center justify-between border-b border-border/60 pb-2.5">
        <div className="flex items-center gap-2.5">
          <span className="flex size-7 items-center justify-center rounded-lg border border-primary/40 bg-primary/10 text-primary">
            <Hash className="size-3.5" />
          </span>
          <h2 className="text-sm font-semibold tracking-[-0.015em] text-foreground">
            标签云
            <span className="ml-1.5 text-[0.6875rem] font-normal text-muted-foreground">Tag Cloud</span>
          </h2>
        </div>
        <span className="rounded-full border border-border/60 bg-muted/70 px-2 py-0.5 text-[0.625rem] font-semibold leading-3 text-primary">
          {pills.length} 标签
        </span>
      </div>

      {/* 区块区：每行一条横向循环滚动带，越靠上越热、滚动越慢；行间距 0.725rem（原 gap-1.5 再 +0.35rem） */}
      <div className="relative mt-2 flex flex-col gap-[0.725rem]">
        {blocks.map((block, blockIndex) => {
          const duration = BLOCK_DURATIONS_SECONDS[blockIndex] ?? BLOCK_DURATIONS_SECONDS.at(-1)!;
          const repeats = repeatsPerCopy(block.length);
          const copyItems = Array.from({ length: repeats }, () => block).flat();

          return (
            <div
              key={`tag-block-${blockIndex}`}
              className="dp-tag-marquee-row group relative py-0.5"
            >
              {/* 两端渐隐，避免标签在边缘被生硬裁断 */}
              <div aria-hidden className="pointer-events-none absolute inset-y-0 left-0 z-10 w-6 bg-gradient-to-r from-muted/50 to-transparent" />
              <div aria-hidden className="pointer-events-none absolute inset-y-0 right-0 z-10 w-6 bg-gradient-to-l from-muted/50 to-transparent" />

              <div
                className="dp-tag-marquee flex w-max items-center gap-2"
                style={{ animationDuration: `${duration}s` }}
              >
                {[0, 1].map((copyIndex) => (
                  <div
                    key={`copy-${copyIndex}`}
                    className="flex shrink-0 items-center gap-2"
                    aria-hidden={copyIndex === 1}
                  >
                    {copyItems.map((pill, itemIndex) => {
                      const active = activeTagIds.includes(pill.id);
                      const isHot = blockIndex === 0 && itemIndex === 0;
                      return (
                        <button
                          key={`${pill.id}-${copyIndex}-${itemIndex}`}
                          type="button"
                          aria-pressed={active}
                          // 第二份副本只是视觉复制，不进入 Tab 序列，避免重复焦点
                          tabIndex={copyIndex === 1 ? -1 : undefined}
                          onClick={() => onToggle(pill.id)}
                          title={`${pill.name} · ${pill.count} 篇${
                            pill.views ? ` · ${pill.views} 次阅读` : ""
                          }`}
                          className={cn(
                            "inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full border transition-colors duration-200",
                            "hover:border-primary/60 hover:bg-primary/10",
                            isHot
                              ? "border-primary/50 bg-primary/10 px-3 py-1 text-xs font-semibold text-foreground"
                              : blockIndex === 0
                                ? "border-border/60 bg-muted/40 px-2.5 py-1 text-xs font-medium text-foreground"
                                : "border-border/50 bg-muted/30 px-2.5 py-1 text-xs text-muted-foreground hover:text-foreground",
                            active && "border-primary/70 bg-primary/15 text-foreground ring-1 ring-primary/60",
                          )}
                        >
                          {isHot && !active && (
                            <Flame className="size-3 text-primary" aria-hidden />
                          )}
                          {pill.color && (
                            <span
                              aria-hidden
                              className="size-1.5 shrink-0 rounded-full"
                              style={{ backgroundColor: pill.color }}
                            />
                          )}
                          <span className={active ? "font-medium text-primary" : undefined}>
                            {pill.name}
                          </span>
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
                ))}
              </div>
            </div>
          );
        })}
      </div>

      {/* 底部：最热标签摘要 */}
      <div className="relative mt-2 flex items-center justify-between border-t border-border/60 pt-2.5 text-[0.6875rem] text-muted-foreground">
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
                {hero.views ? ` / ${hero.views} 阅` : ""}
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
          <span className="select-none text-[0.625rem]">悬停暂停 · 点击筛选</span>
        )}
      </div>
    </section>
  );
}


/**
 * 手机端兜底：部分浏览器（省电模式、"移除动画"、低电量）会连 CSS animation 一起停掉，
 * 表现为「能滚动的行其实纹丝不动」。这里在挂载 1.2s 后检查每个轨道的 transform 是否真的变了，
 * 没变就用 requestAnimationFrame 自己推位移，速度沿用 CSS 上配置的 animation-duration。
 */
function useMarqueeFallback(sectionRef: React.RefObject<HTMLElement | null>) {
  React.useEffect(() => {
    const root = sectionRef.current;
    if (!root) return;
    const tracks = Array.from(root.querySelectorAll<HTMLElement>(".dp-tag-marquee"));
    if (tracks.length === 0) return;

    const timers: number[] = [];
    const frames: number[] = [];

    const probe = window.setTimeout(() => {
      tracks.forEach((track) => {
        const before = getComputedStyle(track).transform;
        timers.push(
          window.setTimeout(() => {
            if (getComputedStyle(track).transform !== before) {
              return; // CSS 动画正常工作
            }
            const half = track.scrollWidth / 2;
            if (half <= 0) return;
            const durationSeconds =
              Number.parseFloat(getComputedStyle(track).animationDuration) || 60;
            const pxPerMs = half / (durationSeconds * 1000);
            let offset = 0;
            let last = performance.now();
            const step = (now: number) => {
              offset = (offset + (now - last) * pxPerMs) % half;
              last = now;
              track.style.transform = `translate3d(${-offset}px, 0, 0)`;
              frames.push(requestAnimationFrame(step));
            };
            frames.push(requestAnimationFrame(step));
          }, 600),
        );
      });
    }, 1200);

    return () => {
      window.clearTimeout(probe);
      timers.forEach((id) => window.clearTimeout(id));
      frames.forEach((id) => cancelAnimationFrame(id));
    };
  }, [sectionRef]);
}
