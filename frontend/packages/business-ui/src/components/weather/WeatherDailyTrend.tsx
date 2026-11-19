"use client";

import { cn } from "@workspace/ui/lib/utils";
import { Icons } from "./icons";
import { getUvLevel, getWeatherCodeIcon } from "./utils";
import { DailyForecast } from "./utils";

interface DailyTrendCardProps {
  label: string;
  date: string;
  icon: string;
  condition: string;
  minTemp: string;
  maxTemp: string;
  sunHour?: string;
  uvIndex?: string;
  isCurrent?: boolean;
}

export function DailyTrendCard({
  label,
  date,
  icon,
  condition,
  minTemp,
  maxTemp,
  sunHour,
  uvIndex,
  isCurrent,
}: DailyTrendCardProps) {
  const min = parseInt(minTemp, 10);
  const max = parseInt(maxTemp, 10);
  const left = !isFinite(min) ? 10 : Math.max(5, Math.min(40, min * 2));
  const right = !isFinite(max) ? 90 : Math.max(60, Math.min(95, 100 - max * 0.8));
  const width = Math.max(10, right - left);
  const uvLevel = getUvLevel(uvIndex || "0");

  return (
    <div className={cn("rounded-xl p-3 border border-border/20 transition-all", isCurrent ? "bg-primary/10 border-primary/30 shadow-sm" : "bg-muted/50 hover:bg-muted")}>
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2 min-w-0">
          <span className="w-5 h-5 text-primary shrink-0">{Icons[icon as keyof typeof Icons] || Icons.cloud}</span>
          <div className="min-w-0">
            <div className="flex items-center gap-1.5 flex-wrap">
              <span className={cn("font-medium text-sm text-foreground", isCurrent && "font-semibold")}>{label}</span>
              <span className="font-mono text-[10px] text-muted-foreground shrink-0">{date}</span>
              {isCurrent && (
                <span className="px-1.5 py-0.5 text-[9px] font-medium text-primary bg-primary/10 rounded-full shrink-0">今天</span>
              )}
            </div>
            <span className="font-mono text-[11px] text-muted-foreground truncate block">{condition}</span>
          </div>
        </div>
        <div className="text-right shrink-0">
          <span className="font-mono font-semibold text-base text-foreground">↑ {maxTemp}° / ↓ {minTemp}°</span>
          <div className="flex items-center gap-1.5 mt-0.5 justify-end flex-wrap">
            {sunHour && (
              <span className="flex items-center gap-0.5 font-mono text-[10px] text-muted-foreground shrink-0">
                <span className="w-3 h-3 text-yellow-400">{Icons.wb_sunny}</span>
                {sunHour}
              </span>
            )}
            <span className={cn("font-mono text-[10px] shrink-0", uvLevel.color)}>UV {uvLevel.label}</span>
          </div>
        </div>
      </div>
      <div className="mt-2.5 relative">
        <div className="h-1.5 w-full bg-muted/30 rounded-full overflow-hidden">
          <div className="h-full bg-gradient-to-r from-primary/30 via-primary to-tertiary rounded-full" style={{ left: `${left}%`, width: `${width}%` }} />
        </div>
        <div className="absolute -top-1 left-[10%] -translate-x-1/2 w-3 h-3 rounded-full bg-primary text-primary-foreground flex items-center justify-center shadow-sm shadow-primary/50 shrink-0">
          <span className="w-2 h-2">{Icons.wb_sunny}</span>
        </div>
        <div className="absolute -top-1 left-[90%] -translate-x-1/2 w-3 h-3 rounded-full bg-tertiary text-tertiary-foreground flex items-center justify-center shadow-sm shadow-tertiary/50 shrink-0">
          <span className="w-2 h-2">{Icons.dark_mode}</span>
        </div>
      </div>
    </div>
  );
}

interface DailyTrendSectionProps {
  dailyForecasts: DailyForecast[];
  condition: string;
  conditionIcon: string;
}

export function DailyTrendSection({ dailyForecasts, condition, conditionIcon }: DailyTrendSectionProps) {
  if (!dailyForecasts || dailyForecasts.length === 0) return null;

  // 取前 3 天
  const forecasts = dailyForecasts.slice(0, 3);
        const labels: readonly string[] = ["今天", "明天", "后天"];

        return (
    <div className="w-full">
      <div className="flex items-center justify-between mb-2 flex-wrap gap-2">
        <div className="flex items-center gap-1.5 shrink-0">
          <span className="w-4 h-4 text-primary">{Icons.date_range}</span>
          <span className="font-medium text-sm text-foreground tracking-wide uppercase">未来 3 天趋势</span>
        </div>
        <span className="font-mono text-[11px] text-muted-foreground shrink-0">sunHour / range</span>
      </div>
      <div className="space-y-2">
        {forecasts.map((f, i) => {
          const labels = ["今天", "明天", "后天"];
          const today = new Date();
          const targetDate = new Date(today);
          targetDate.setDate(today.getDate() + i);
          const dateStr = targetDate.toLocaleDateString("zh-CN", { month: "short", day: "numeric" });

          // 获取天气图标 - 从 weatherCode 推导
          const weatherCode = f.uvIndexDaily || "0"; // 临时用 uvIndexDaily，实际需要 weatherCode
          const dayIcon = i === 0 ? conditionIcon : getWeatherCodeIcon(weatherCode);
          const label = labels[i] ?? "第" + (i + 1) + "天";

          return (
            <DailyTrendCard
              key={f.date || i.toString()}
              label={label}
              date={dateStr}
              icon={dayIcon}
              condition={condition}
              minTemp={f.minTempC ? `${f.minTempC}°C` : "--"}
              maxTemp={f.maxTempC ? `${f.maxTempC}°C` : "--"}
              sunHour={f.sunHour ?? undefined}
              uvIndex={f.uvIndexDaily}
              isCurrent={i === 0}
            />
          );
        })}
      </div>
    </div>
  );
}

export interface WeatherDailyTrendProps {
  dailyForecasts: DailyForecast[];
  condition: string;
  conditionIcon: string;
}

export function WeatherDailyTrend({ dailyForecasts, condition, conditionIcon }: WeatherDailyTrendProps) {
  return <DailyTrendSection dailyForecasts={dailyForecasts} condition={condition} conditionIcon={conditionIcon} />;
}