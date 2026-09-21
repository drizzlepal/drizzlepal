"use client";

import { useState, useEffect, useRef, useCallback } from "react";

const SIDEBAR_MIN = 300;
const SIDEBAR_MAX = 440;
const SIDEBAR_COLLAPSE = 180;

export function useSidebarResize() {
  const [sidebarWidth, setSidebarWidth] = useState(() => {
    if (typeof window === "undefined") return SIDEBAR_MIN;
    return Number(localStorage.getItem("sidebar_width")) || SIDEBAR_MIN;
  });
  const [collapsed, setCollapsed] = useState(() => {
    if (typeof window === "undefined") return false;
    return localStorage.getItem("sidebar_collapsed") === "true";
  });
  const resizing = useRef(false);

  useEffect(() => {
    localStorage.setItem("sidebar_width", String(sidebarWidth));
  }, [sidebarWidth]);

  useEffect(() => {
    localStorage.setItem("sidebar_collapsed", String(collapsed));
  }, [collapsed]);

  const handleMouseDown = useCallback(
    (e: React.MouseEvent) => {
      e.preventDefault();
      resizing.current = true;
      const startX = e.clientX;
      const startWidth = sidebarWidth;

      const handleMouseMove = (e2: MouseEvent) => {
        if (!resizing.current) return;
        const newWidth = startWidth + (e2.clientX - startX);
        if (newWidth <= SIDEBAR_COLLAPSE) {
          setCollapsed(true);
          setSidebarWidth(SIDEBAR_MIN);
        } else {
          setCollapsed(false);
          setSidebarWidth(Math.min(SIDEBAR_MAX, Math.max(SIDEBAR_MIN, newWidth)));
        }
      };

      const handleMouseUp = () => {
        resizing.current = false;
        document.removeEventListener("mousemove", handleMouseMove);
        document.removeEventListener("mouseup", handleMouseUp);
      };

      document.addEventListener("mousemove", handleMouseMove);
      document.addEventListener("mouseup", handleMouseUp);
    },
    [sidebarWidth],
  );

  return {
    sidebarWidth,
    collapsed,
    handleMouseDown,
    gridTemplateColumns: collapsed
      ? "52px 8px 1fr"
      : `${sidebarWidth}px 8px 1fr`,
  };
}
