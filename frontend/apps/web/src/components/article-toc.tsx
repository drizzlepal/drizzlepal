"use client";

import { useEffect, useRef, useState } from "react";
import { cn } from "@workspace/ui/lib/utils";

interface TocHeading {
  id: string;
  text: string;
  level: number;
}

/** 顶部吸顶导航高度（h-16 = 4rem），与 app/layout.tsx 的 PageLayoutHeader 保持一致。 */
const NAVBAR_HEIGHT = 64;

/** 标题层级缩进：h1 最浅，h4 及以下统一最深。 */
function indentClass(level: number): string {
  if (level <= 1) return "pl-1.5";
  if (level === 2) return "pl-3.5";
  if (level === 3) return "pl-5.5";
  return "pl-7";
}

/**
 * 文章详情页左侧悬浮大纲导航。
 *
 * - 正文标题由 `@workspace/ui` 的 markdown 解析器注入 slug id，水合后从
 *   最近 `article` 内的 `.markdown-body` 提取标题列表（服务端渲染为空，不产生水合差异）。
 * - 悬浮在正文（max-w-[52rem] 居中 + px-6）左侧：left = 50% - 27.5rem - 15rem，
 *   视口需 ≥ 85rem，故仅 2xl 以上显示。
 * - 滚动监听高亮当前章节；点击按「导航 + 吸顶元信息条」的实际高度滚动定位。
 * - 正文图片懒加载撑开会整体下移标题，ResizeObserver 监听 article 尺寸变化重算，
 *   否则高亮会停留在图片加载前的错误位置。
 */
export function ArticleToc() {
  const [headings, setHeadings] = useState<TocHeading[]>([]);
  const [activeId, setActiveId] = useState("");
  const rootRef = useRef<HTMLElement | null>(null);

  // 水合后从正文 DOM 提取标题（markdown.ts 渲染时已注入 id）。
  useEffect(() => {
    const root = rootRef.current?.closest("article");
    if (!root) return;
    const els = Array.from(
      root.querySelectorAll<HTMLElement>(
        ".markdown-body h1[id], .markdown-body h2[id], .markdown-body h3[id], .markdown-body h4[id], .markdown-body h5[id], .markdown-body h6[id]",
      ),
    );
    // 大纲数据只能在水合后从正文 DOM 一次性提取（SSR 渲染为空以避免水合差异）
    // eslint-disable-next-line react-hooks/set-state-in-effect
    setHeadings(
      els.map((el) => ({
        id: el.id,
        text: el.textContent?.trim() ?? "",
        level: Number(el.tagName.slice(1)),
      })),
    );
  }, []);

  // 滚动监听：点亮视口内最近一个已越过阈值的标题（rAF 节流）。
  useEffect(() => {
    if (headings.length === 0) return;
    let raf = 0;
    const compute = () => {
      raf = 0;
      const sticky = document.querySelector<HTMLElement>("[data-article-sticky]");
      // 余量取视口高度的一成：章节标题还没贴近吸顶区、内容已在阅读位置时就点亮，
      // 避免「正在看下一节、高亮还停在上一节」的滞后感。
      const threshold =
        NAVBAR_HEIGHT +
        (sticky?.offsetHeight ?? 0) +
        Math.round(window.innerHeight * 0.1);
      let current = "";
      for (const { id } of headings) {
        const el = document.getElementById(id);
        if (el && el.getBoundingClientRect().top <= threshold) {
          current = id;
        }
      }
      // 滚到底部时兜底点亮最后一项（避免短尾章节永远不高亮）。
      if (window.innerHeight + window.scrollY >= document.documentElement.scrollHeight - 2) {
        current = headings[headings.length - 1]?.id ?? current;
      }
      setActiveId(current);
    };
    const schedule = () => {
      if (!raf) raf = window.requestAnimationFrame(compute);
    };
    compute();
    window.addEventListener("scroll", schedule, { passive: true });
    window.addEventListener("resize", schedule);
    // 图片懒加载/字体加载撑开布局会移动标题位置：内容尺寸一变就重算高亮。
    const article = rootRef.current?.closest("article");
    let resizeObserver: ResizeObserver | undefined;
    if (article) {
      resizeObserver = new ResizeObserver(schedule);
      resizeObserver.observe(article);
    }
    return () => {
      window.removeEventListener("scroll", schedule);
      window.removeEventListener("resize", schedule);
      resizeObserver?.disconnect();
      if (raf) window.cancelAnimationFrame(raf);
    };
  }, [headings]);

  const scrollToHeading = (id: string) => {
    const el = document.getElementById(id);
    if (!el) return;
    const sticky = document.querySelector<HTMLElement>("[data-article-sticky]");
    const offset = NAVBAR_HEIGHT + (sticky?.offsetHeight ?? 0) + 12;
    window.scrollTo({
      top: el.getBoundingClientRect().top + window.scrollY - offset,
      behavior: "smooth",
    });
    history.replaceState(null, "", `#${id}`);
  };

  if (headings.length === 0) {
    return <div ref={(el) => { rootRef.current = el; }} className="hidden" />;
  }

  return (
    <nav
      ref={(el) => { rootRef.current = el; }}
      aria-label="文章大纲"
      className="fixed left-[calc(50%-42.5rem)] top-40 z-20 hidden w-60 2xl:block"
    >
      <p className="mb-2 px-1.5 text-xs font-medium text-muted-foreground">文章大纲</p>
      <ul className="toc-scrollbar max-h-[calc(100vh-13rem)] space-y-0.5 overflow-y-auto pb-4">
        {headings.map((heading) => (
          <li key={heading.id}>
            <button
              type="button"
              onClick={() => scrollToHeading(heading.id)}
              className={cn(
                "block w-full truncate border-l-2 py-1 pr-2 text-left text-xs leading-5 transition-colors",
                indentClass(heading.level),
                activeId === heading.id
                  ? "border-primary font-medium text-primary"
                  : "border-border/60 text-muted-foreground hover:border-primary/40 hover:text-foreground",
              )}
            >
              {heading.text}
            </button>
          </li>
        ))}
      </ul>
    </nav>
  );
}
