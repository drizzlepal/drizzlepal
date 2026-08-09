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
  /** 默认尺寸（horizontal 为宽度，vertical 为高度），单位 rem */
  defaultSize?: number;
  /** 最小尺寸，单位 rem；不传则默认使用 defaultSize * 3 / 5 */
  minSize?: number;
  /** 最大尺寸，单位 rem；不传则不限制 */
  maxSize?: number;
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
  maxSize,
  size: controlledSize,
  onSizeChange,
  className,
}: ResizableContainerProps) {
  const isControlled = controlledSize !== undefined;
  const resolvedMinSize = minSize ?? defaultSize * 0.6;
  const [selfSize, setSelfSize] = useState(() => {
    if (typeof window === "undefined") return defaultSize;
    const savedSize = Number(window.localStorage.getItem(`resizable_${direction}_size`));
    return Number.isFinite(savedSize) && savedSize >= resolvedMinSize ? savedSize : defaultSize;
  });
  const resizing = useRef(false);
  const containerRef = useRef<HTMLDivElement | null>(null);

  const size = (isControlled ? controlledSize : selfSize) ?? defaultSize;

  useEffect(() => {
    if (typeof window === "undefined") return;
    window.localStorage.setItem(`resizable_${direction}_size`, String(size));
  }, [direction, size]);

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
        let nextSize = startSize + delta;
        nextSize = maxSize ? Math.min(maxSize, Math.max(resolvedMinSize, nextSize)) : Math.max(resolvedMinSize, nextSize);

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
    [direction, isControlled, maxSize, onSizeChange, resolvedMinSize, size],
  );

  const panelStyle = direction === "horizontal"
    ? { width: `${size}rem`, minWidth: `${resolvedMinSize}rem`, maxWidth: maxSize ? `${maxSize}rem` : undefined }
    : { height: `${size}rem`, minHeight: `${resolvedMinSize}rem`, maxHeight: maxSize ? `${maxSize}rem` : undefined };

  return (
    <div
      ref={containerRef}
      className={`relative flex min-h-0 ${direction === "horizontal" ? "w-full flex-row" : "h-full flex-col"} ${className ?? ""}`}
      data-direction={direction}
      style={panelStyle}
      suppressHydrationWarning
    >
      <div className="min-h-0 flex-1">{children}</div>
      <div
        className={
          direction === "horizontal"
            ? "absolute top-0 right-0 z-10 h-full w-[0.625rem] cursor-col-resize before:absolute before:top-[0.2rem] before:right-[0.1625rem] before:bottom-[0.2rem] before:w-[0.3rem] before:rounded-full before:border before:border-border/80 before:bg-border/15 after:absolute after:top-1/2 after:right-[0.075rem] after:h-12 after:w-[0.125rem] after:-translate-y-1/2 after:rounded-full after:bg-border/70 hover:before:bg-border/25 hover:after:bg-foreground/40"
            : "absolute right-0 bottom-0 left-0 z-10 h-[0.625rem] cursor-row-resize before:absolute before:right-[0.2rem] before:bottom-[0.1625rem] before:left-[0.2rem] before:h-[0.3rem] before:rounded-full before:border before:border-border/80 before:bg-border/15 after:absolute after:right-1/2 after:bottom-[0.075rem] after:h-[0.125rem] after:w-12 after:translate-x-1/2 after:rounded-full after:bg-border/70 hover:before:bg-border/25 hover:after:bg-foreground/40"
        }
        id="sidebarResizeHandle"
        onMouseDown={handleMouseDown}
      />
    </div>
  );
}
