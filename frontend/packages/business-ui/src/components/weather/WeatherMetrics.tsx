"use client";

import { cn } from "@workspace/ui/lib/utils";
import { getUvLevel } from "./utils";

interface WeatherMetricsProps {
  precipMM: string;
  cloudCover: string;
  uvIndex: string;
  pressure: string;
}

export function WeatherMetrics({
  precipMM,
  cloudCover,
  uvIndex,
  pressure,
}: WeatherMetricsProps) {
  const uvLevel = getUvLevel(uvIndex);

  const formatValue = (val: string, suffix: string): string => {
    const num = parseFloat(val.replace(suffix, ""));
    if (isNaN(num)) return "--";
    return num.toString();
  };

  return (
    <div className="grid grid-cols-4 gap-2 mt-4 pt-3 border-t border-border/30 text-center">
      <div className="bg-muted/50 rounded-lg py-1.5 px-1 border border-border/20">
        <span className="block font-mono text-[10px] text-muted-foreground">降水</span>
        <span className="font-mono font-semibold text-sm text-primary">{formatValue(precipMM, " mm")} mm</span>
      </div>
      <div className="bg-muted/50 rounded-lg py-1.5 px-1 border border-border/20">
        <span className="block font-mono text-[10px] text-muted-foreground">云量</span>
        <span className="font-mono font-semibold text-sm text-foreground">{formatValue(cloudCover, "%")}%</span>
      </div>
      <div className="bg-muted/50 rounded-lg py-1.5 px-1 border border-border/20">
        <span className="block font-mono text-[10px] text-muted-foreground">UV指数</span>
        <span className={cn("font-mono font-semibold text-sm", uvLevel.color)}>
          {uvIndex}
          <span className={cn("text-[10px] font-normal ml-0.5", uvLevel.color)}>
            {uvLevel.label}
          </span>
        </span>
      </div>
      <div className="bg-muted/50 rounded-lg py-1.5 px-1 border border-border/20">
        <span className="block font-mono text-[10px] text-muted-foreground">气压</span>
        <span className="font-mono font-semibold text-sm text-purple-400">{formatValue(pressure, " hPa")} hPa</span>
      </div>
    </div>
  );
}