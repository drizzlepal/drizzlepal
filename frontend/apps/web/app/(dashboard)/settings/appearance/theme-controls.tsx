"use client";

import * as React from "react";
import { RotateCcw, Save } from "lucide-react";

import { getErrorMessage } from "@workspace/commons/errors";
import { toast } from "@workspace/ui/lib/sonner";
import { Button } from "@workspace/ui/components/button";
import { useTheme } from "@workspace/ui/components/theme-provider";

import { useAppearance } from "@/components/appearance-provider";
import { resolveAppearanceThemePreference, type AppearanceSetting } from "@/lib/appearance";
import { updateCurrentUserSetting, updateSystemSetting } from "@/lib/settings-api";

import { BrandControls, EmphasisControls, StatusControls, TextControls } from "./controls/color-controls";
import { BorderControls, ChartControls } from "./controls/border-chart-controls";
import { BrandingControls } from "./controls/branding-controls";
import { DensityControls } from "./controls/density-controls";
import { ModeControls } from "./controls/mode-controls";
import { RadiusControls } from "./controls/radius-controls";
import { ScaleControls } from "./controls/scale-controls";
import { ensureAppearance, type ControlContext } from "./controls/shared";
import { ShadowControls } from "./controls/shadow-controls";
import { OverlayControls, PanelSurfaceControls } from "./controls/surface-controls";
import { TypographyControls } from "./controls/typography-controls";

const SETTING_KEY = "ui.appearance";

export function ThemeControls() {
  const { resolvedTheme, setTheme } = useTheme();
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

  const pref = resolveAppearanceThemePreference(currentAppearance);

  const updateAppearance = React.useCallback(
    (updater: (current: AppearanceSetting) => AppearanceSetting) => {
      setAppearance(updater(ensureAppearance(appearance)));
    },
    [appearance, setAppearance],
  );

  const controls = React.useMemo<ControlContext>(
    () => ({
      themeMode,
      pref,
      appearance: currentAppearance,
      update: updateAppearance,
    }),
    [themeMode, pref, currentAppearance, updateAppearance],
  );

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
        await updateCurrentUserSetting(SETTING_KEY, currentAppearance);
      } else {
        await updateSystemSetting(SETTING_KEY, currentAppearance);
      }
      // 重新同步外观 cookie：SSR（generateMetadata 标题/图标）立即读到最新值，无需重新登录
      await fetch("/api/session/appearance").catch(() => null);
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
    <div className="flex flex-col gap-7">
      <div className="sticky top-0 z-10 flex flex-col gap-1.5 border-b border-border/50 bg-background/95 py-2 backdrop-blur-sm">
        <Button
          onClick={() => saveSetting("user")}
          disabled={savingUser}
          size="sm"
          className="w-full gap-2"
        >
          <Save className="size-4" />
          {savingUser ? "保存中…" : "保存个人设置"}
        </Button>
        <Button
          variant="outline"
          size="sm"
          onClick={() => saveSetting("system")}
          disabled={savingSystem}
          className="w-full gap-2"
        >
          <Save className="size-4" />
          {savingSystem ? "保存中…" : "保存系统设置"}
        </Button>
        <Button variant="ghost" size="sm" onClick={handleReset} className="w-full gap-2">
          <RotateCcw className="size-4" />
          恢复默认预览
        </Button>
      </div>

      <BrandingControls controls={controls} />

      <ModeControls controls={controls} />

      <ScaleControls controls={controls} />

      <BrandControls controls={controls} />
      <StatusControls controls={controls} />
      <TextControls controls={controls} />
      <EmphasisControls controls={controls} />

      <PanelSurfaceControls controls={controls} />
      <OverlayControls controls={controls} />
      <BorderControls controls={controls} />
      <ChartControls controls={controls} />

      <RadiusControls controls={controls} />
      <TypographyControls controls={controls} />
      <DensityControls controls={controls} />
      <ShadowControls controls={controls} />
    </div>
  );
}