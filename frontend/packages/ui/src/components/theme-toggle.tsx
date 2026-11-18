"use client";

import * as React from "react";
import { Button } from "@workspace/ui/components/button";
import { animateIfAllowed, stopAnimation } from "@workspace/ui/lib/motion";
import { Tooltip, TooltipContent, TooltipTrigger } from "@workspace/ui/components/tooltip";
import { useTheme } from "@workspace/ui/components/theme-provider";

const themes = ["light", "dark", "system"] as const;

interface ThemeToggleProps {
  className?: string;
  iconClassName?: string;
  onToggle?: (nextTheme: string) => void;
}

export function ThemeToggle({ className, iconClassName, onToggle }: ThemeToggleProps) {
  const { theme, resolvedTheme, setTheme } = useTheme();
  const [mounted, setMounted] = React.useState(false);
  const iconRef = React.useRef<HTMLSpanElement>(null);

  React.useEffect(() => {
    setMounted(true);
  }, []);

  React.useEffect(() => {
    if (!mounted) return;
    const animation = animateIfAllowed(iconRef.current, {
      rotate: [0, resolvedTheme === "dark" ? 180 : -180, 0],
      scale: [1, 0.82, 1.12, 1],
      duration: 520,
      ease: "out(4)",
    });

    return () => stopAnimation(animation);
  }, [mounted, resolvedTheme]);

  const cycleTheme = () => {
    const idx = themes.indexOf(theme as typeof themes[number]);
    const next = themes[(idx + 1) % themes.length]!;
    setTheme(next);
    onToggle?.(next);
  };

  if (!mounted) {
    return (
      <Button className={cnThemeButton(className)} type="button" variant="ghost" size="icon" aria-label="Toggle theme">
        <span ref={iconRef} className={iconClassName}>
          <svg viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" width="16" height="16">
            <circle cx="10" cy="10" r="4"/>
            <path d="M10 1v2M10 17v2M1 10h2M17 10h2M3.5 3.5l1.4 1.4M15.1 15.1l1.4 1.4M3.5 16.5l1.4-1.4M15.1 4.9l1.4-1.4"/>
          </svg>
        </span>
      </Button>
    );
  }

  const isDark = resolvedTheme === "dark";
  const isSystem = theme === "system";
  // 图标按钮必须有可读名称：按钮里只有一张装饰性 SVG，不给 aria-label 的话
  // 读屏和 axe 的 button-name 审计都只看到「按钮」。文案与 Tooltip 保持一致，
  // 避免 label-content-name-mismatch。
  const actionLabel = isSystem ? "跟随系统" : isDark ? "切换到亮色" : "切换到暗色";

  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <Button
          className={cnThemeButton(className)}
          onClick={cycleTheme}
          type="button"
          variant="ghost"
          size="icon"
          aria-label={actionLabel}
        >
          <span ref={iconRef} className={iconClassName} aria-hidden="true">
            {isSystem ? (
              <svg viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" width="16" height="16">
                <rect x="1.5" y="2.5" width="17" height="12" rx="2"/>
                <path d="M7.5 17.5h5M10 14.5v3"/>
              </svg>
            ) : isDark ? (
              <svg viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" width="16" height="16">
                <path d="M17.39 15.14A7.33 7.33 0 0 1 11.75 1.02 7.33 7.33 0 1 0 17.39 15.14z"/>
              </svg>
            ) : (
              <svg viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" width="16" height="16">
                <circle cx="10" cy="10" r="4"/>
                <path d="M10 1v2M10 17v2M1 10h2M17 10h2M3.5 3.5l1.4 1.4M15.1 15.1l1.4 1.4M3.5 16.5l1.4-1.4M15.1 4.9l1.4-1.4"/>
              </svg>
            )}
          </span>
        </Button>
      </TooltipTrigger>
      <TooltipContent side="bottom" sideOffset={8}>
        {theme === "system" ? "跟随系统" : isDark ? "切换到亮色" : "切换到暗色"}
      </TooltipContent>
    </Tooltip>
  );
}

function cnThemeButton(className?: string) {
  return [
    "ui-control-surface inline-flex size-(--control-h-md) items-center justify-center backdrop-blur-2xl transition-[background,border-color,box-shadow,color,transform] duration-150 hover:-translate-y-[0.0625rem] hover:bg-accent active:translate-y-0 active:scale-[0.97]",
    className,
  ].filter(Boolean).join(" ")
}
