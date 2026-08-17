"use client";

import { useState, useEffect, useRef, useCallback, type ReactNode, type MouseEvent } from "react";
import { animateIfAllowed, stopAnimation } from "@workspace/ui/lib/motion";

const DEFAULT_SIZE = 13.75;

type SplitDirection = "horizontal" | "vertical";

function getRootFontSize() {
  if (typeof window === "undefined") return 16;

  const rootFontSize = Number.parseFloat(window.getComputedStyle(document.documentElement).fontSize);

  return Number.isFinite(rootFontSize) && rootFontSize > 0 ? rootFontSize : 16;
}

interface ResizableContainerProps {
  children: ReactNode;
  direction?: SplitDirection;
  /** 初始尺寸（horizontal 为左侧宽度，vertical 为上方高度），单位 rem；仅用于初始化 */
  defaultSize?: number;
  /** 最小尺寸，单位 rem；不传则使用 defaultSize，若大于 defaultSize 则按 defaultSize 处理 */
  minSize?: number;
  /** 受控模式：当前尺寸，单位 rem */
  size?: number;
  /** 受控模式：拖拽回调（尺寸变化） */
  onSizeChange?: (size: number) => void;
  className?: string;
}

export function ResizableContainer({
  children,
  direction = "horizontal",
  defaultSize = DEFAULT_SIZE,
  minSize,
  size: controlledSize,
  onSizeChange,
  className,
}: ResizableContainerProps) {
  const isControlled = controlledSize !== undefined;
  const effectiveMinSize = Math.min(minSize ?? defaultSize, defaultSize);
  const [selfSize, setSelfSize] = useState(() => Math.max(defaultSize, effectiveMinSize));
  const [containerSize, setContainerSize] = useState<number | null>(null);
  const resizing = useRef(false);
  const containerRef = useRef<HTMLDivElement | null>(null);

  const resolvedMaxSize =
    containerSize === null ? undefined : Math.max(effectiveMinSize, containerSize - effectiveMinSize);

  const clampSize = useCallback(
    (value: number) => {
      const lower = Math.max(effectiveMinSize, value);
      return resolvedMaxSize === undefined ? lower : Math.min(resolvedMaxSize, lower);
    },
    [effectiveMinSize, resolvedMaxSize],
  );

  const size = clampSize((isControlled ? controlledSize : selfSize) ?? defaultSize);

  useEffect(() => {
    if (typeof window === "undefined") return;
    const parent = containerRef.current?.parentElement;
    if (!parent) return;

    const measure = () => {
      let total = 0;
      for (const child of Array.from(parent.children)) {
        total += direction === "horizontal" ? child.clientWidth : child.clientHeight;
      }
      setContainerSize(total / getRootFontSize());
    };

    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(parent);
    return () => observer.disconnect();
  }, [direction]);

  useEffect(() => {
    if (resizing.current) return;

    const animation = animateIfAllowed(
      containerRef.current,
      {
        opacity: [0.78, 1],
        translateX: direction === "horizontal" ? [-10, 0] : 0,
        translateY: direction === "vertical" ? [-10, 0] : 0,
        duration: 320,
        ease: "out(4)",
      },
    );

    return () => stopAnimation(animation);
  }, [direction]);

  const handleMouseDown = useCallback(
    (e: MouseEvent) => {
      e.preventDefault();
      resizing.current = true;
      const start = direction === "horizontal" ? e.clientX : e.clientY;
      const startSize = size;
      const rootFontSize = getRootFontSize();

      document.body.style.cursor = direction === "horizontal" ? "col-resize" : "row-resize";
      document.body.style.userSelect = "none";

      const handleMouseMove = (e2: globalThis.MouseEvent) => {
        if (!resizing.current) return;
        const delta = (direction === "horizontal" ? e2.clientX - start : e2.clientY - start) / rootFontSize;
        const nextSize = clampSize(startSize + delta);

        if (isControlled) {
          onSizeChange?.(nextSize);
        } else {
          setSelfSize(nextSize);
        }
      };

      const handleMouseUp = () => {
        resizing.current = false;
        document.body.style.cursor = "";
        document.body.style.userSelect = "";
        document.removeEventListener("mousemove", handleMouseMove);
        document.removeEventListener("mouseup", handleMouseUp);
      };

      document.addEventListener("mousemove", handleMouseMove);
      document.addEventListener("mouseup", handleMouseUp);
    },
    [clampSize, direction, isControlled, onSizeChange, size],
  );

  const panelStyle = direction === "horizontal"
    ? {
      width: `${size}rem`,
      minWidth: `${effectiveMinSize}rem`,
      maxWidth: resolvedMaxSize === undefined ? undefined : `${resolvedMaxSize}rem`,
    }
    : {
      height: `${size}rem`,
      minHeight: `${effectiveMinSize}rem`,
      maxHeight: resolvedMaxSize === undefined ? undefined : `${resolvedMaxSize}rem`,
    };

  return (
    <div
      ref={containerRef}
      className={`relative flex min-h-0 ${direction === "horizontal" ? "w-full flex-row" : "h-full flex-col"} ${className ?? ""}`}
      data-direction={direction}
      style={panelStyle}
      suppressHydrationWarning
    >
      <div className="min-h-0 flex-1 overflow-auto">{children}</div>
      <div
        className={
          direction === "horizontal"
            ? "absolute top-0 right-0 z-10 h-full w-2.5 cursor-col-resize after:absolute after:top-0 after:right-[0.09375rem] after:bottom-0 after:w-[0.0625rem] after:border-l after:border-dashed after:border-border/70"
            : "absolute right-0 bottom-0 left-0 z-10 h-2.5 cursor-row-resize after:absolute after:right-0 after:bottom-[0.09375rem] after:left-0 after:h-[0.0625rem] after:border-t after:border-dashed after:border-border/70"
        }
        id="sidebarResizeHandle"
        onMouseDown={handleMouseDown}
      />
    </div>
  );
}
