"use client";

import { Icons } from "./icons";
import { calculateDayLength, formatValue, getMoonIcon, translateMoonPhase } from "./utils";

interface WeatherAstronomyProps {
  sunrise?: string;
  sunset?: string;
  moonrise?: string;
  moonset?: string;
  moonIllumination?: string;
  moonPhase?: string;
}

export function WeatherAstronomy({
  sunrise,
  sunset,
  moonrise,
  moonset,
  moonIllumination,
  moonPhase,
}: WeatherAstronomyProps) {
  if (!sunrise && !sunset && !moonrise && !moonset) return null;

  const moonIcon = getMoonIcon(moonPhase);

  return (
    <div className="rounded-xl bg-muted/50 border border-border/20 p-3">
      <div className="flex items-center justify-between mb-2 flex-wrap gap-2">
        <div className="flex items-center gap-1.5 shrink-0">
          <span className="w-4 h-4 text-primary">{Icons.routine}</span>
          <span className="font-medium text-sm text-foreground tracking-wide uppercase">天文与日月天象</span>
        </div>
        {moonIllumination && (
          <span className="font-mono text-[11px] text-primary shrink-0">{formatValue(moonIllumination, "%")} 照度</span>
        )}
      </div>
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
        <div className="rounded-lg bg-muted/30 p-2.5 border border-border/20 space-y-3">
          <div className="flex items-center justify-between text-muted-foreground flex-wrap gap-2">
            <span className="flex items-center gap-1 text-sm font-medium text-primary shrink-0">
              <span className="w-4 h-4">{Icons.wb_sunny}</span>太阳轨迹
            </span>
            <span className="font-mono text-[10px] text-muted-foreground shrink-0">时长 {calculateDayLength(sunrise, sunset)}</span>
          </div>
          <div className="relative h-2">
            <div className="h-full w-full bg-muted/50 rounded-full overflow-hidden">
              <div className="h-full bg-gradient-to-r from-primary/40 via-primary to-tertiary rounded-full" style={{ width: "64%" }} />
            </div>
            <div className="absolute -top-1.5 left-[64%] -translate-x-1/2 w-4 h-4 rounded-full bg-primary text-primary-foreground flex items-center justify-center shadow-md shadow-primary/50 shrink-0">
              <span className="w-2 h-2">{Icons.wb_sunny}</span>
            </div>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <span className="block text-[9px] text-muted-foreground">日出</span>
              <span className="text-foreground font-semibold font-mono text-[11px]">{sunrise || "--"}</span>
            </div>
            <div className="text-right">
              <span className="block text-[9px] text-muted-foreground">日落</span>
              <span className="text-foreground font-semibold font-mono text-[11px]">{sunset || "--"}</span>
            </div>
          </div>
        </div>
        <div className="rounded-lg bg-muted/30 p-2.5 border border-border/20 space-y-3">
          <div className="flex items-center justify-between mb-1 flex-wrap gap-2">
            <span className="flex items-center gap-1 text-sm font-medium text-primary shrink-0">
              <span className="w-4 h-4">{Icons.dark_mode}</span>月相
            </span>
            {moonIllumination && (
              <span className="font-mono text-[10px] text-primary font-semibold shrink-0">{formatValue(moonIllumination, "%")} 照度</span>
            )}
          </div>
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-full bg-primary/20 border border-primary/40 flex items-center justify-center text-primary shrink-0">
              <span className="w-6 h-6">{Icons[moonIcon as keyof typeof Icons] || Icons.circle}</span>
            </div>
            <div className="min-w-0">
              <span className="block font-medium text-sm text-foreground truncate">{moonPhase || "未知"}</span>
              <span className="block font-mono text-[10px] text-muted-foreground truncate">{translateMoonPhase(moonPhase)}</span>
            </div>
          </div>
          <div className="grid grid-cols-2 gap-4 pt-2 border-t border-border/20">
            <div>
              <span className="block text-[9px] text-muted-foreground">月出</span>
              <span className="text-foreground font-mono text-[11px]">{moonrise || "--"}</span>
            </div>
            <div className="text-right">
              <span className="block text-[9px] text-muted-foreground">月落</span>
              <span className="text-foreground font-mono text-[11px]">{moonset || "--"}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

