"use client";

import { Maximize2, Minimize2, RefreshCw, Sun, Moon } from "lucide-react";
import { useTheme } from "@workspace/ui/components/theme-provider";
import { toast } from "@workspace/ui/lib/sonner";

export type Period = "1d" | "7d" | "30d";

export const PERIODS: { value: Period; label: string }[] = [
  { value: "1d", label: "今日实时" },
  { value: "7d", label: "近 7 天" },
  { value: "30d", label: "近 30 天" },
];

export type AutoRefreshInterval = "off" | "5s" | "10s" | "30s";

export const INTERVAL_OPTS: { value: AutoRefreshInterval; label: string }[] = [
  { value: "off", label: "关闭" },
  { value: "5s", label: "5 秒" },
  { value: "10s", label: "10 秒" },
  { value: "30s", label: "30 秒" },
];

interface ConsoleTopBarProps {
  period: Period;
  onPeriodChange: (next: Period) => void;
  refreshing: boolean;
  onRefresh: () => void;
  autoRefreshInterval: AutoRefreshInterval;
  onIntervalChange: (next: AutoRefreshInterval) => void;
  isFullscreen: boolean;
  onToggleFullscreen: () => void;
}

/** 控制台顶栏：周期选择、刷新、自动刷新、全屏。 */
export function ConsoleTopBar({
  period,
  onPeriodChange,
  refreshing,
  onRefresh,
  autoRefreshInterval,
  onIntervalChange,
  isFullscreen,
  onToggleFullscreen,
}: ConsoleTopBarProps) {
  const { theme, setTheme, resolvedTheme } = useTheme();
  return (
    <div className="tel-panel flex flex-wrap items-center gap-x-6 gap-y-2 px-4 py-2.5">
      <span className="tel-mono text-sm font-bold tracking-[0.08em] text-tel-cyan">
        DRIZZLEPAL <span className="text-tel-faint">{"//"}</span> 站长指挥台
      </span>
      <span className="tel-label hidden lg:inline">TELEMETRY_CONSOLE</span>
      <div className="ml-auto flex items-center gap-2">
        {PERIODS.map((p) => (
          <button
            key={p.value}
            type="button"
            onClick={() => onPeriodChange(p.value)}
            className={`tel-mono border px-2.5 py-1 text-xs transition-colors ${
              period === p.value
                ? "border-tel-cyan bg-tel-cyan text-[#0a0d14]"
                : "border-tel-border-tinted text-tel-cyan hover:bg-tel-cyan/10"
            }`}
          >
            {p.label}
          </button>
        ))}
        <button
          type="button"
          onClick={onRefresh}
          disabled={refreshing}
          className="flex items-center gap-1.5 tel-mono border border-tel-border-tinted px-2.5 py-1 text-xs text-tel-cyan transition-colors hover:bg-tel-cyan/10 disabled:opacity-50"
        >
          <RefreshCw
            className={`size-3 ${refreshing ? "animate-spin" : ""}`}
          />
          {refreshing ? "SYNCING" : "REFRESH"}
        </button>
        <select
          value={autoRefreshInterval}
          onChange={(e) =>
            onIntervalChange(e.target.value as AutoRefreshInterval)
          }
          disabled={refreshing}
          className="tel-mono border border-tel-border-tinted bg-tel-surface-inset px-2 py-1 text-xs text-tel-text focus:outline-none focus:border-tel-cyan"
        >
          {INTERVAL_OPTS.map((opt) => (
            <option key={opt.value} value={opt.value}>
              {opt.label}
            </option>
          ))}
        </select>
        <button
          type="button"
          onClick={onToggleFullscreen}
          className="tel-mono border border-tel-border-tinted px-2.5 py-1 text-xs text-tel-cyan transition-colors hover:bg-tel-cyan/10"
          title="全屏"
        >
          {isFullscreen ? (
            <Minimize2 className="size-3" />
          ) : (
            <Maximize2 className="size-3" />
          )}
        </button>
        <button
          type="button"
          onClick={() => setTheme(resolvedTheme === "dark" ? "light" : "dark")}
          className="tel-mono border border-tel-border-tinted px-2.5 py-1 text-xs text-tel-cyan transition-colors hover:bg-tel-cyan/10"
          title={resolvedTheme === "dark" ? "切换到亮色模式" : "切换到暗色模式"}
        >
          {resolvedTheme === "dark" ? (
            <Sun className="size-3" />
          ) : (
            <Moon className="size-3" />
          )}
        </button>
      </div>
    </div>
  );
}
