"use client";

import * as React from "react";

interface ScrollRevealProps {
  className?: string;
  children: React.ReactNode;
  /**
   * 需要应用淡入淡出的元素选择器。
   * 默认匹配文章正文 `.markdown-body` 的直接子块；
   * 首页文章列表可传 `[data-feed-reveal]`。
   */
  selector?: string;
}

const REVEAL_CLASS = "scroll-reveal";
const VISIBLE_CLASS = "is-visible";
/** 与观察器的 rootMargin 保持一致：视口上下各收 6%。 */
const EDGE_RATIO = 0.06;

/**
 * 滚动淡入淡出容器。
 *
 * 对 selector 匹配到的元素：
 * - 首屏已在视口内的元素保持可见，避免水合后闪动；
 * - 滚动进入视口时淡入，离开视口时淡出（IntersectionObserver + CSS transition）；
 * - 动态追加的节点（如首页「加载更多」新增卡片）通过 MutationObserver 自动纳入；
 * - 系统开启「减少动态效果」时跳过动画，内容直接可见。
 */
export function ScrollReveal({
  className,
  children,
  selector = ".markdown-body > *",
}: ScrollRevealProps) {
  const containerRef = React.useRef<HTMLDivElement>(null);

  React.useEffect(() => {
    const container = containerRef.current;
    if (!container) return;
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;

    const isWithinRevealViewport = (element: HTMLElement) => {
      const viewportHeight =
        window.innerHeight || document.documentElement.clientHeight;
      const edge = viewportHeight * EDGE_RATIO;
      const rect = element.getBoundingClientRect();
      return rect.top < viewportHeight - edge && rect.bottom > edge;
    };

    const observed: HTMLElement[] = [];
    const prepared = new WeakSet<HTMLElement>();
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          entry.target.classList.toggle(VISIBLE_CLASS, entry.isIntersecting);
        });
      },
      { rootMargin: "-6% 0px -6% 0px" },
    );

    const prepare = (element: HTMLElement) => {
      if (prepared.has(element)) return;
      prepared.add(element);
      observed.push(element);
      element.classList.add(REVEAL_CLASS);
      if (isWithinRevealViewport(element)) {
        element.classList.add(VISIBLE_CLASS);
      }
      observer.observe(element);
    };

    container.querySelectorAll<HTMLElement>(selector).forEach(prepare);

    // 动态追加的节点（如首页「加载更多」新增卡片）自动纳入观察
    const mutationObserver = new MutationObserver((mutations) => {
      mutations.forEach((mutation) => {
        mutation.addedNodes.forEach((node) => {
          if (!(node instanceof HTMLElement)) return;
          if (node.matches(selector)) prepare(node);
          node.querySelectorAll<HTMLElement>(selector).forEach(prepare);
        });
      });
    });
    mutationObserver.observe(container, { childList: true, subtree: true });

    return () => {
      mutationObserver.disconnect();
      observer.disconnect();
      observed.forEach((element) => {
        element.classList.remove(REVEAL_CLASS, VISIBLE_CLASS);
      });
    };
  }, [selector]);

  return (
    <div ref={containerRef} className={className}>
      {children}
    </div>
  );
}
