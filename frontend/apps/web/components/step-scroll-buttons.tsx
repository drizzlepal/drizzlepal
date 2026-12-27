"use client";

import {
  useCallback,
  useEffect,
  useRef,
  useState,
  type MouseEvent as ReactMouseEvent,
} from "react";
import { ChevronsDown, ChevronsUp } from "lucide-react";
import { Button } from "@workspace/ui/components/button";

type Direction = "up" | "down";

/** 判定已到页首/页尾的像素容差，避免浏览器取整导致按钮闪烁。 */
const EDGE_TOLERANCE = 1;
/** 单击滚动一屏的比例。 */
const STEP_RATIO = 0.8;
/** 单击与双击的区分窗口，略小于系统常见的双击间隔。 */
const DOUBLE_CLICK_DELAY_MS = 240;
/** 双击直达页尾后，页面因图片/评论懒加载变高时继续贴住页尾的时间窗口。 */
const EDGE_FOLLOW_WINDOW_MS = 2000;

/**
 * 找到元素所在的实际滚动容器。
 *
 * - 长文详情页（/article/[id]）整页滚动，返回 null，操作 window；
 * - 内容管理详情页（/contents/[id]）在管理后台的 overflow-auto main 内滚动。
 */
function findScrollableAncestor(element: HTMLElement | null): HTMLElement | null {
  let current = element?.parentElement ?? null;
  while (
    current &&
    current !== document.body &&
    current !== document.documentElement
  ) {
    const { overflowY } = window.getComputedStyle(current);
    if (
      overflowY === "auto" ||
      overflowY === "scroll" ||
      overflowY === "overlay"
    ) {
      return current;
    }
    current = current.parentElement;
  }
  return null;
}

function prefersReducedMotion(): boolean {
  return (
    typeof window.matchMedia === "function" &&
    window.matchMedia("(prefers-reduced-motion: reduce)").matches
  );
}

function performScroll(
  container: HTMLElement | null,
  direction: Direction,
  toEdge: boolean,
) {
  const behavior: ScrollBehavior = prefersReducedMotion() ? "auto" : "smooth";
  const sign = direction === "up" ? -1 : 1;

  if (container) {
    const maxScroll = Math.max(
      0,
      container.scrollHeight - container.clientHeight,
    );
    const target = toEdge
      ? direction === "up"
        ? 0
        : maxScroll
      : Math.min(
          maxScroll,
          Math.max(
            0,
            container.scrollTop +
              sign *
                Math.max(240, Math.round(container.clientHeight * STEP_RATIO)),
          ),
        );
    container.scrollTo({ top: target, behavior });
    return;
  }

  const maxScroll = Math.max(
    0,
    document.documentElement.scrollHeight - window.innerHeight,
  );
  const target = toEdge
    ? direction === "up"
      ? 0
      : maxScroll
    : Math.min(
        maxScroll,
        Math.max(
          0,
          window.scrollY +
            sign *
              Math.max(240, Math.round(window.innerHeight * STEP_RATIO)),
        ),
      );
  window.scrollTo({ top: target, behavior });
}

interface StepScrollButtonsProps {
  className?: string;
}

/**
 * 内容详情页步进滚动按钮。
 *
 * - 单击：向上或向下滚动约 80% 视口高度；
 * - 双击：直接回到页首或页尾；
 * - 位于页首时隐藏上按钮，位于页尾时隐藏下按钮，内容不足一屏时两个都隐藏。
 */
export function StepScrollButtons({ className }: StepScrollButtonsProps) {
  const rootRef = useRef<HTMLDivElement>(null);
  const containerRef = useRef<HTMLElement | null>(null);
  const timersRef = useRef<Partial<Record<Direction, number>>>({});
  const edgeDirectionRef = useRef<Direction | null>(null);
  const edgeTimerRef = useRef<number | null>(null);
  const lastMaxScrollRef = useRef(0);
  const [showUp, setShowUp] = useState(false);
  const [showDown, setShowDown] = useState(false);

  const cancelEdgeFollow = useCallback(() => {
    edgeDirectionRef.current = null;
    if (edgeTimerRef.current) {
      window.clearTimeout(edgeTimerRef.current);
      edgeTimerRef.current = null;
    }
  }, []);

  const extendEdgeFollow = useCallback(() => {
    if (edgeTimerRef.current) window.clearTimeout(edgeTimerRef.current);
    edgeTimerRef.current = window.setTimeout(() => {
      edgeDirectionRef.current = null;
      edgeTimerRef.current = null;
    }, EDGE_FOLLOW_WINDOW_MS);
  }, []);

  useEffect(() => {
    const root = rootRef.current;
    if (!root) return;

    const container = findScrollableAncestor(root);
    containerRef.current = container;

    const updateVisibility = () => {
      const maxScroll = container
        ? Math.max(0, container.scrollHeight - container.clientHeight)
        : Math.max(
            0,
            document.documentElement.scrollHeight - window.innerHeight,
          );
      const scrollTop = container ? container.scrollTop : window.scrollY;
      const scrollable = maxScroll > EDGE_TOLERANCE;

      // 双击去页尾后图片/评论懒加载会撑高页面，此时继续贴住新的页尾。
      if (
        edgeDirectionRef.current === "down" &&
        maxScroll > lastMaxScrollRef.current + EDGE_TOLERANCE
      ) {
        performScroll(container, "down", true);
        extendEdgeFollow();
      }
      lastMaxScrollRef.current = maxScroll;

      setShowUp(scrollable && scrollTop > EDGE_TOLERANCE);
      setShowDown(scrollable && scrollTop < maxScroll - EDGE_TOLERANCE);
    };

    updateVisibility();
    const frame = window.requestAnimationFrame(updateVisibility);

    if (container) {
      container.addEventListener("scroll", updateVisibility, { passive: true });
    } else {
      window.addEventListener("scroll", updateVisibility, { passive: true });
    }
    window.addEventListener("resize", updateVisibility);
    window.addEventListener("wheel", cancelEdgeFollow, { passive: true });
    window.addEventListener("touchstart", cancelEdgeFollow, { passive: true });
    window.addEventListener("keydown", cancelEdgeFollow);

    let resizeObserver: ResizeObserver | undefined;
    if (typeof ResizeObserver !== "undefined") {
      resizeObserver = new ResizeObserver(updateVisibility);
      if (container) {
        resizeObserver.observe(container);
        if (container.firstElementChild instanceof HTMLElement) {
          resizeObserver.observe(container.firstElementChild);
        }
      } else if (document.body) {
        resizeObserver.observe(document.body);
      }
    }

    const timers = timersRef.current;
    return () => {
      window.cancelAnimationFrame(frame);
      if (container) {
        container.removeEventListener("scroll", updateVisibility);
      } else {
        window.removeEventListener("scroll", updateVisibility);
      }
      window.removeEventListener("resize", updateVisibility);
      window.removeEventListener("wheel", cancelEdgeFollow);
      window.removeEventListener("touchstart", cancelEdgeFollow);
      window.removeEventListener("keydown", cancelEdgeFollow);
      resizeObserver?.disconnect();
      cancelEdgeFollow();
      Object.values(timers).forEach((timer) => {
        if (timer) window.clearTimeout(timer);
      });
      timersRef.current = {};
    };
  }, [cancelEdgeFollow, extendEdgeFollow]);

  const handleClick = (
    direction: Direction,
    event: ReactMouseEvent<HTMLButtonElement>,
  ) => {
    const timers = timersRef.current;
    cancelEdgeFollow();

    if (event.detail >= 2) {
      const pending = timers[direction];
      if (pending) {
        window.clearTimeout(pending);
        timers[direction] = undefined;
      }
      performScroll(containerRef.current, direction, true);
      if (direction === "down") {
        edgeDirectionRef.current = "down";
        extendEdgeFollow();
      }
      return;
    }

    if (event.detail === 1) {
      const pending = timers[direction];
      if (pending) window.clearTimeout(pending);
      timers[direction] = window.setTimeout(() => {
        timers[direction] = undefined;
        performScroll(containerRef.current, direction, false);
      }, DOUBLE_CLICK_DELAY_MS);
      return;
    }

    // 键盘触发的 click（detail=0）没有双击语义，直接步进。
    performScroll(containerRef.current, direction, false);
  };

  const buttonClassName =
    "pointer-events-auto rounded-full border-border/70 bg-background/90 shadow-md backdrop-blur";

  return (
    <div
      ref={rootRef}
      data-slot="step-scroll-buttons"
      className={
        className ??
        "pointer-events-none fixed right-4 bottom-24 z-30 flex flex-col gap-2 sm:right-6 sm:bottom-8"
      }
    >
      {showUp ? (
        <Button
          type="button"
          variant="outline"
          size="icon"
          data-slot="step-scroll-up"
          aria-label="向上滚动一屏，双击回到页首"
          title="单击向上滚动一屏，双击回到页首"
          className={buttonClassName}
          onClick={(event) => handleClick("up", event)}
        >
          <ChevronsUp className="size-4" />
        </Button>
      ) : null}
      {showDown ? (
        <Button
          type="button"
          variant="outline"
          size="icon"
          data-slot="step-scroll-down"
          aria-label="向下滚动一屏，双击直达页尾"
          title="单击向下滚动一屏，双击直达页尾"
          className={buttonClassName}
          onClick={(event) => handleClick("down", event)}
        >
          <ChevronsDown className="size-4" />
        </Button>
      ) : null}
    </div>
  );
}
