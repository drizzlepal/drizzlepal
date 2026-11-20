"use client";

import { cn } from "@workspace/ui/lib/utils";
import { Icons } from "./icons";
import { getWeatherCodeIcon } from "./utils";

interface HourlyForecast {
  time: string;
  tempC: string;
  feelsLikeC: string;
  weatherCode: string;
  precipMM: string;
  windKmph: string;
}

interface HourlyCardProps {
  hour: HourlyForecast;
  isCurrent: boolean;
  hasRain: boolean;
}

export function HourlyCard({ hour, isCurrent, hasRain }: HourlyCardProps) {
  const iconName = getWeatherCodeIcon(hour.weatherCode);
  return (
    <div
      className={cn(
        "snap-start shrink-0 w-19.5 rounded-2xl p-2 flex flex-col items-center justify-between text-center transition-all",
        isCurrent
          ? "bg-primary/15 border border-primary/30 shadow-sm"
          : "bg-muted/50 hover:bg-muted border border-border/20",
      )}
    >
      <span
        className={cn(
          "font-mono text-[11px]",
          isCurrent ? "text-primary font-bold" : "text-muted-foreground",
        )}
      >
        {hour.time}
      </span>
      <span
        className="w-5 h-5 text-primary"
        style={{ fontVariationSettings: '"FILL" 1' }}
      >
        {Icons[iconName as keyof typeof Icons] || Icons.cloud}
      </span>
      <span className="font-semibold text-sm text-foreground">
        {hour.tempC}°
      </span>
      <span className="font-mono text-[10px] text-muted-foreground">
        体感 {hour.feelsLikeC}°
      </span>
      <div className="mt-1 pt-1 w-full border-t border-border/20 flex flex-col items-center">
        <span
          className={cn(
            "font-mono text-[10px]",
            hasRain ? "text-primary font-medium" : "text-primary",
          )}
        >
          {parseFloat(hour.precipMM).toFixed(0)}% 雨
        </span>
        <span className="font-mono text-[9px] text-muted-foreground">
          {hour.windKmph} km/h
        </span>
      </div>
    </div>
  );
}

interface HourlyForecastProps {
  forecasts: HourlyForecast[];
  containerRef: React.RefObject<HTMLDivElement | null>;
}

export function HourlyForecastSection({
  forecasts,
  containerRef,
}: HourlyForecastProps) {
  if (forecasts.length === 0) return null;

  return (
    <div className="w-full">
      <div className="flex items-center justify-between mb-2 flex-wrap gap-2">
        <div className="flex items-center gap-1.5 shrink-0">
          <span className="w-4 h-4 text-primary">{"\u23F1"}</span>
          <span className="font-medium text-sm text-foreground tracking-wide uppercase">
            逐 3 小时预报
          </span>
        </div>
        <span className="font-mono text-[11px] text-muted-foreground shrink-0">
          hourly[] · 24H
        </span>
      </div>
      <div
        ref={containerRef}
        className="flex gap-2 overflow-x-auto pb-2 pt-1 -mx-1 px-1 scrollbar-none snap-x"
        onWheel={(e) => {
          if (e.deltaY !== 0) {
            e.currentTarget.scrollLeft += e.deltaY;
            e.preventDefault();
          }
        }}
      >
        {forecasts.slice(0, 8).map((h, i) => (
          <HourlyCard
            key={i}
            hour={h}
            isCurrent={i === 4}
            hasRain={parseFloat(h.precipMM) > 0}
          />
        ))}
      </div>
    </div>
  );
}

export interface WeatherHourlyForecastProps {
  forecasts: HourlyForecast[];
  containerRef: React.RefObject<HTMLDivElement>;
}

export function WeatherHourlyForecast({
  forecasts,
  containerRef,
}: WeatherHourlyForecastProps) {
  return (
    <HourlyForecastSection forecasts={forecasts} containerRef={containerRef} />
  );
}
