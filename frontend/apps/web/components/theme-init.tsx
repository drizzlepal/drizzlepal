"use client";

import { useLayoutEffect } from "react";

/**
 * 主题初始化：在首帧绘制前解析并应用主题（消除刷新时明暗跳变）。
 *
 * 不通过 React 渲染 <script> 标签，避免 React 19 对组件内 <script> 的警告：
 *   Encountered a script tag while rendering React component.
 *   Scripts inside React components are never executed when rendering on the client.
 *
 * 逻辑与原内联 <script id="theme-init"> 完全一致：
 *   1. 优先读取 localStorage 中的 theme（light/dark/system）；
 *   2. 回落读取 <html data-session-theme>（服务端透传的 SSR 主题偏好）；
 *   3. 再回落缺省 "system"；
 *   4. 按实际明暗给 <html> 添加 .dark 类并设置 colorScheme；
 *   5. 写回 drizzlepal_theme / drizzlepal_theme_mode cookie，供下次 SSR 直接读取。
 *
 * useLayoutEffect 在 DOM 变更后、浏览器首次绘制前同步执行，因此不会出现主题闪屏。
 */
export function ThemeInit() {
  useLayoutEffect(() => {
    try {
      const stored = localStorage.getItem("theme");
      let theme =
        stored === "light" || stored === "dark" || stored === "system"
          ? stored
          : null;
      if (!theme) {
        const session = document.documentElement.getAttribute("data-session-theme");
        if (session === "light" || session === "dark" || session === "system") {
          theme = session;
        }
      }
      if (!theme) theme = "system";
      const isDark =
        theme === "dark" ||
        (theme === "system" &&
          window.matchMedia &&
          window.matchMedia("(prefers-color-scheme: dark)").matches);
      const root = document.documentElement;
      root.classList.toggle("dark", !!isDark);
      root.style.colorScheme = isDark ? "dark" : "light";
      const cookieAttrs = "path=/; max-age=31536000; samesite=lax";
      document.cookie = "drizzlepal_theme=" + theme + "; " + cookieAttrs;
      document.cookie = "drizzlepal_theme_mode=" + (isDark ? "dark" : "light") + "; " + cookieAttrs;
    } catch (e) {}
  }, []);

  return null;
}
