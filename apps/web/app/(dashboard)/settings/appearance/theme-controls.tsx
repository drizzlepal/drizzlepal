"use client";

import * as React from "react";
import { Monitor, Moon, RotateCcw, Save, Sun } from "lucide-react";

import { getErrorMessage } from "@workspace/commons/errors";
import { toast } from "@workspace/ui/lib/sonner";
import { Button } from "@workspace/ui/components/button";
import { ColorPicker } from "@workspace/ui/components/color-picker";
import { Tooltip, TooltipContent, TooltipTrigger } from "@workspace/ui/components/tooltip";
import { useTheme } from "@workspace/ui/components/theme-provider";

import { useAppearance } from "@/components/appearance-provider";
import { isRecord, type AppearanceSetting } from "@/lib/appearance";
import { updateCurrentUserSetting, updateSystemSetting } from "@/lib/settings-api";

const SETTING_KEY = "ui.appearance";

function readToken(token: unknown, theme: "light" | "dark"): string {
  if (typeof token === "string") return token;
  if (isRecord(token)) {
    const value = token[theme];
    return typeof value === "string" ? value : "";
  }
  return "";
}

function parseAlpha(rgba: string): number {
  const match = rgba.match(/rgba\([^,]+,\s*[^,]+,\s*[^,]+,\s*([\d.]+)\)/);
  return match?.[1] ? parseFloat(match[1]) : 1;
}

function setAlpha(rgba: string, alpha: number): string {
  if (rgba.startsWith("rgba(")) {
    return rgba.replace(
      /(rgba\([^,]+,\s*[^,]+,\s*[^,]+,\s*)([\d.]+)(\))/,
      `$1${alpha}$3`,
    );
  }
  if (rgba.startsWith("rgb(")) {
    return rgba.replace("rgb(", "rgba(").replace(")", `, ${alpha})`);
  }
  return `rgba(255,255,255,${alpha})`;
}

function resolveRenderedColor(variableName: string, fallback: string): string {
  if (typeof document === "undefined") return fallback;
  const el = document.createElement("span");
  el.style.color = `var(${variableName})`;
  el.style.position = "absolute";
  el.style.opacity = "0";
  el.style.pointerEvents = "none";
  document.body.appendChild(el);
  const resolved = getComputedStyle(el).color;
  el.remove();
  if (resolved.startsWith("rgb(")) {
    return resolved.replace("rgb(", "rgba(").replace(")", ", 1)");
  }
  if (resolved.startsWith("rgba(")) {
    return resolved;
  }
  return fallback;
}

function ensureAppearance(setting: AppearanceSetting | null): AppearanceSetting {
  if (setting) return { ...setting };
  return {
    defaultTheme: "dark",
    enableSystemTheme: false,
    radius: "1rem",
    tokens: {
      base: {
        primary: {
          light: "rgba(59, 130, 246, 1)",
          dark: "rgba(96, 165, 250, 1)",
        },
        card: {
          light: "rgba(255,255,255,0.74)",
          dark: "rgba(28,28,30,0.72)",
        },
        sidebar: {
          background: {
            light: "rgba(255,255,255,0.72)",
            dark: "rgba(28,28,30,0.74)",
          },
        },
      },
    },
  };
}

function patchThemeValue(value: unknown, next: string): { light: string; dark: string } {
  const light = isRecord(value) && typeof value.light === "string" ? value.light : next;
  const dark = isRecord(value) && typeof value.dark === "string" ? value.dark : next;
  return { light: next || light, dark: next || dark };
}

export function ThemeControls() {
  const { theme, resolvedTheme, setTheme } = useTheme();
  const { appearance, setAppearance } = useAppearance();
  const [savingUser, setSavingUser] = React.useState(false);
  const [savingSystem, setSavingSystem] = React.useState(false);
  const [mounted, setMounted] = React.useState(false);

  React.useEffect(() => {
    setMounted(true);
  }, []);

  const themeMode = resolvedTheme === "light" ? "light" : "dark";

  const currentAppearance = React.useMemo(
    () => ensureAppearance(appearance),
    [appearance],
  );

  const updateAppearance = React.useCallback(
    (updater: (current: AppearanceSetting) => AppearanceSetting) => {
      setAppearance(updater(ensureAppearance(appearance)));
    },
    [appearance, setAppearance],
  );

  const primaryValue = mounted
    ? resolveRenderedColor("--primary", "rgba(59, 130, 246, 1)")
    : "rgba(59, 130, 246, 1)";
  const sidebarValue = mounted
    ? resolveRenderedColor("--sidebar", "rgba(255,255,255,0.72)")
    : "rgba(255,255,255,0.72)";

  const base = isRecord(currentAppearance.tokens) && isRecord(currentAppearance.tokens.base)
    ? currentAppearance.tokens.base
    : {};
  const cardToken = base.card;
  const cardValue = readToken(cardToken, themeMode) || "rgba(255,255,255,0.74)";
  const cardAlpha = parseAlpha(cardValue);
  const radiusString = typeof currentAppearance.radius === "string" ? currentAppearance.radius : "1rem";
  const radiusValue = parseFloat(radiusString) || 1;

  const handleModeChange = (nextTheme: "light" | "dark" | "system") => {
    setTheme(nextTheme);
    updateAppearance((current) => ({
      ...current,
      enableSystemTheme: nextTheme === "system",
      defaultTheme: nextTheme === "light" ? "light" : "dark",
    }));
  };

  const handlePrimaryChange = (color: string) => {
    updateAppearance((current) => {
      const tokens = isRecord(current.tokens) ? { ...current.tokens } : {};
      const nextBase = isRecord(tokens.base) ? { ...tokens.base } : {};
      nextBase.primary = patchThemeValue(nextBase.primary, color);
      nextBase.ring = patchThemeValue(nextBase.ring, color);
      tokens.base = nextBase;
      return { ...current, tokens };
    });
  };

  const handleRadiusChange = (value: string) => {
    updateAppearance((current) => ({ ...current, radius: value }));
  };

  const handleCardAlphaChange = (alpha: number) => {
    updateAppearance((current) => {
      const tokens = isRecord(current.tokens) ? { ...current.tokens } : {};
      const nextBase = isRecord(tokens.base) ? { ...tokens.base } : {};
      const currentCard = readToken(nextBase.card, themeMode) || cardValue;
      nextBase.card = patchThemeValue(nextBase.card, setAlpha(currentCard, alpha));
      tokens.base = nextBase;
      return { ...current, tokens };
    });
  };

  const handleSidebarChange = (color: string) => {
    updateAppearance((current) => {
      const tokens = isRecord(current.tokens) ? { ...current.tokens } : {};
      const nextBase = isRecord(tokens.base) ? { ...tokens.base } : {};
      const sidebar = isRecord(nextBase.sidebar) ? { ...nextBase.sidebar } : {};
      sidebar.background = patchThemeValue(sidebar.background, color);
      nextBase.sidebar = sidebar;
      tokens.base = nextBase;
      return { ...current, tokens };
    });
  };

  const handleReset = () => {
    setTheme("dark");
    setAppearance(null);
  };

  const saveSetting = async (scope: "user" | "system") => {
    if (scope === "user") {
      setSavingUser(true);
    } else {
      setSavingSystem(true);
    }
    try {
      if (scope === "user") {
        await updateCurrentUserSetting(SETTING_KEY, { value: currentAppearance });
      } else {
        await updateSystemSetting(SETTING_KEY, { value: currentAppearance });
      }
      toast.success(scope === "user" ? "个人主题设置已保存" : "系统主题设置已保存");
    } catch (error) {
      toast.error("保存失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    } finally {
      if (scope === "user") {
        setSavingUser(false);
      } else {
        setSavingSystem(false);
      }
    }
  };

  if (!mounted) return null;

  return (
    <div className="flex flex-col gap-6">
      <Section title="外观模式">
        <div className="flex gap-1.5">
          {[
            { value: "light" as const, icon: Sun, label: "亮色" },
            { value: "dark" as const, icon: Moon, label: "暗色" },
            { value: "system" as const, icon: Monitor, label: "跟随系统" },
          ].map(({ value, icon: Icon, label }) => (
            <Tooltip key={value}>
              <TooltipTrigger asChild>
                <Button
                  variant={theme === value ? "default" : "outline"}
                  size="sm"
                  onClick={() => handleModeChange(value)}
                  className="flex-1"
                >
                  <Icon className="size-4" />
                  <span className="ml-1.5 text-xs">{label}</span>
                </Button>
              </TooltipTrigger>
              <TooltipContent>{label}</TooltipContent>
            </Tooltip>
          ))}
        </div>
      </Section>

      <Section title="主题色">
        <ColorPicker value={primaryValue} onChange={handlePrimaryChange} previewLabel="主色预览" />
      </Section>

      <Section title="圆角">
        <div className="flex items-center gap-3">
          <input
            type="range"
            min={0}
            max={3}
            step={0.125}
            value={radiusValue}
            onChange={(e) => handleRadiusChange(`${e.target.value}rem`)}
            className="h-1.5 flex-1 cursor-pointer appearance-none rounded-full bg-border accent-primary"
          />
          <span className="w-12 shrink-0 text-right font-mono text-xs text-muted-foreground">
            {radiusValue.toFixed(3)}rem
          </span>
        </div>
      </Section>

      <Section title="卡片透明度">
        <div className="flex items-center gap-3">
          <input
            type="range"
            min={0}
            max={1}
            step={0.01}
            value={cardAlpha}
            onChange={(e) => handleCardAlphaChange(parseFloat(e.target.value))}
            className="h-1.5 flex-1 cursor-pointer appearance-none rounded-full bg-border accent-primary"
          />
          <span className="w-12 shrink-0 text-right font-mono text-xs text-muted-foreground">
            {Math.round(cardAlpha * 100)}%
          </span>
        </div>
      </Section>

      <Section title="侧边栏背景">
        <ColorPicker value={sidebarValue} onChange={handleSidebarChange} previewLabel="侧边栏" />
      </Section>

      <div className="flex flex-col gap-2 border-t border-border/50 pt-4">
        <Button onClick={() => saveSetting("user")} disabled={savingUser} className="w-full gap-2">
          <Save className="size-4" />
          {savingUser ? "保存中…" : "保存个人设置"}
        </Button>
        <Button
          variant="outline"
          onClick={() => saveSetting("system")}
          disabled={savingSystem}
          className="w-full gap-2"
        >
          <Save className="size-4" />
          {savingSystem ? "保存中…" : "保存系统设置"}
        </Button>
        <Button variant="ghost" onClick={handleReset} className="w-full gap-2">
          <RotateCcw className="size-4" />
          恢复默认预览
        </Button>
      </div>
    </div>
  );
}

function Section({
  title,
  children,
}: {
  title: string;
  children: React.ReactNode;
}) {
  return (
    <div className="space-y-2.5">
      <h3 className="text-xs font-medium uppercase tracking-wider text-muted-foreground">
        {title}
      </h3>
      {children}
    </div>
  );
}
