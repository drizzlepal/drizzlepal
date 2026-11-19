"use client";

import { cn } from "@workspace/ui/lib/utils";
import { Icons } from "./icons";
import { formatValue, extractValue, hasValue } from "./utils";

interface WeatherDeepMetricsProps {
  humidity?: string;
  wind?: string;
  windDirDegree?: string;
  visibility?: string;
  visibilityMiles?: string;
  pressure?: string;
  pressureInches?: string;
}

export function WeatherDeepMetrics({
  humidity,
  wind,
  windDirDegree,
  visibility,
  visibilityMiles,
  pressure,
  pressureInches,
}: WeatherDeepMetricsProps) {
  return (
    <div className="w-full">
      <div className="flex items-center justify-between mb-2 flex-wrap gap-2">
        <div className="flex items-center gap-1.5 shrink-0">
          <span className="w-4 h-4 text-primary">{Icons.equalizer}</span>
          <span className="font-medium text-sm text-foreground tracking-wide uppercase">深度气象指标</span>
        </div>
        <span className="font-mono text-[11px] text-muted-foreground shrink-0">wttr.in/metrics</span>
      </div>
      <div className="grid grid-cols-2 gap-2.5">
        {hasValue(humidity) && (
          <MetricCard
            label="空气湿度"
            subLabel="humidity"
            value={formatValue(extractValue(humidity!, "%"), "%")}
            icon="humidity_percentage"
            iconColor="text-primary"
            status="舒适适宜"
            statusColor="text-primary"
            detail={`相对湿度 ${extractValue(humidity!, "%")}%`}
          />
        )}
        {hasValue(wind) && (
          <MetricCard
            label="风向风力"
            subLabel="wind"
            value={formatValue(extractValue(wind!, " km/h"), "km/h")}
            icon="air"
            iconColor="text-primary"
            status={hasValue(windDirDegree) ? `${windDirDegree}° ${wind?.split(" ").pop() || ""}` : undefined}
            statusColor="text-primary"
            detail={`约 ${(parseFloat(extractValue(wind!, " km/h")) / 3.6).toFixed(1)} m/s`}
          />
        )}
        {hasValue(visibility) && (
          <MetricCard
            label="能见度"
            subLabel="visibility"
            value={formatValue(extractValue(visibility!, " km"), "km")}
            icon="visibility"
            iconColor="text-emerald-400"
            status={hasValue(visibilityMiles) ? formatValue(extractValue(visibilityMiles!, " miles"), "miles") : undefined}
            statusColor="text-emerald-400"
            detail="视界极佳 · 无雾霾阻挡"
          />
        )}
        {hasValue(pressure) && (
          <MetricCard
            label="大气压强"
            subLabel="pressure"
            value={formatValue(extractValue(pressure!, " hPa"), "hPa")}
            icon="compress"
            iconColor="text-purple-400"
            status={hasValue(pressureInches) ? formatValue(extractValue(pressureInches!, " inHg"), "inHg") : undefined}
            statusColor="text-muted-foreground"
            detail="标准大气压 · 稳定气团"
          />
        )}
      </div>
    </div>
  );
}

interface MetricCardProps {
  label: string;
  subLabel: string;
  value: string;
  icon: string;
  iconColor: string;
  status?: string;
  statusColor?: string;
  detail?: string;
}

function MetricCard({
  label,
  subLabel,
  value,
  icon,
  iconColor,
  status,
  statusColor,
  detail,
}: MetricCardProps) {
  if (value === "--") return null;
  return (
    <div className="rounded-xl bg-muted/50 border border-border/20 p-3 hover:border-primary/30 transition-colors">
      <div className="flex items-start justify-between gap-2">
        <div className="flex items-center gap-2.5 min-w-0">
          <span className={cn("w-5 h-5 shrink-0", iconColor)}>{Icons[icon as keyof typeof Icons] || Icons.circle}</span>
          <div className="min-w-0">
            <span className="block font-medium text-sm text-foreground truncate">{label}</span>
            <span className="block font-mono text-[10px] text-muted-foreground truncate">{subLabel}</span>
          </div>
        </div>
        <div className="text-right flex-shrink-0">
          <span className="block font-mono font-semibold text-base text-foreground">{value}</span>
          {status && <span className={cn("block font-mono text-[10px]", statusColor || "text-muted-foreground")}>{status}</span>}
        </div>
      </div>
      {detail && <span className="block mt-1.5 font-mono text-[10px] text-muted-foreground truncate">{detail}</span>}
    </div>
  );
}