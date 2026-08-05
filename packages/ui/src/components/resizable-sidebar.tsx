"use client";

import { useState, useEffect, useRef, useCallback, type ReactNode, type MouseEvent } from "react";
import { animateIfAllowed, stopAnimation } from "@workspace/ui/lib/motion";

const DEFAULT_MIN = 300;
const DEFAULT_MAX = 440;

interface ResizableSidebarProps {
  children: ReactNode;
  /** 最小宽度（默认 300），拖拽不可低于此值 */
  minWidth?: number;
  /** 最大宽度（默认 440） */
  maxWidth?: number;
  /** 折叠阈值，拖拽到该值以下时添加 sidebar-collapsed 类 */
  collapseThreshold?: number;
  /** 受控模式：侧栏宽度（传此值则进入受控模式） */
  width?: number;
  /** 受控模式：是否折叠 */
  collapsed?: boolean;
  /** 受控模式：拖拽回调（替换内部 resize 逻辑） */
  onWidthChange?: (width: number, collapsed: boolean) => void;
}

export function ResizableSidebar({
  children,
  minWidth = DEFAULT_MIN,
  maxWidth = DEFAULT_MAX,
  collapseThreshold,
  width: controlledWidth,
  collapsed: controlledCollapsed,
  onWidthChange,
}: ResizableSidebarProps) {
  const isControlled = controlledWidth !== undefined;
  const threshold = collapseThreshold ?? Math.floor(minWidth * 0.5);

  const [selfWidth, setSelfWidth] = useState(() => {
    if (typeof window === "undefined") return minWidth;
    const savedWidth = Number(window.localStorage.getItem("sidebar_width"));
    return Number.isFinite(savedWidth) && savedWidth >= minWidth ? savedWidth : minWidth;
  });
  const [selfCollapsed, setSelfCollapsed] = useState(
    () => typeof window !== "undefined" && window.localStorage.getItem("sidebar_collapsed") === "true",
  );
  const resizing = useRef(false);
  const asideRef = useRef<HTMLElement | null>(null);

  const width = (isControlled ? controlledWidth : selfWidth) ?? minWidth;
  const collapsed = isControlled ? (controlledCollapsed ?? false) : selfCollapsed;

  useEffect(() => {
    document.documentElement.style.setProperty("--sidebar-width", `${width}px`);
  }, [width]);

  useEffect(() => {
    if (isControlled) return;
    localStorage.setItem("sidebar_width", String(selfWidth));
  }, [selfWidth, isControlled]);

  useEffect(() => {
    if (isControlled) return;
    localStorage.setItem("sidebar_collapsed", String(selfCollapsed));
  }, [selfCollapsed, isControlled]);

  useEffect(() => {
    if (resizing.current) return;

    const animation = animateIfAllowed(asideRef.current, collapsed
      ? {
          opacity: [1, 0.72, 1],
          scaleX: [1, 0.98, 1],
          transformOrigin: "left center",
          duration: 260,
          ease: "out(3)",
        }
      : {
          opacity: [0.78, 1],
          translateX: [-10, 0],
          duration: 320,
          ease: "out(4)",
        });

    return () => stopAnimation(animation);
  }, [collapsed]);

  const handleMouseDown = useCallback(
    (e: MouseEvent) => {
      e.preventDefault();
      resizing.current = true;
      const startX = e.clientX;
      const startWidth = width;

      document.body.style.cursor = "col-resize";
      document.body.style.userSelect = "none";

      const handleMouseMove = (e2: globalThis.MouseEvent) => {
        if (!resizing.current) return;
        let newWidth = startWidth + (e2.clientX - startX);
        newWidth = Math.min(maxWidth, Math.max(minWidth, newWidth));
        const shouldCollapse = newWidth <= threshold;

        if (isControlled) {
          onWidthChange?.(newWidth, shouldCollapse);
        } else {
          setSelfWidth(newWidth);
          setSelfCollapsed(shouldCollapse);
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
    [isControlled, onWidthChange, width, minWidth, maxWidth, threshold],
  );

  return (
    <>
      <aside
        ref={asideRef}
        className={`left-sidebar${collapsed ? " sidebar-collapsed" : ""}`}
        style={{ width: `${width}px` }}
        suppressHydrationWarning
      >
        <div className="left-sidebar-inner">{children}</div>
      </aside>
      <div
        className="sidebar-resize-wrap"
        id="sidebarResizeHandle"
        onMouseDown={handleMouseDown}
      >
        <div className="sidebar-resize-knob" />
      </div>
    </>
  );
}
