"use client";

import { Icons } from "./icons";

interface WeatherCurrentProps {
  temperature: string;
  feelsLike: string;
  condition: string;
  conditionIcon: string;
  maxTemp?: string;
  minTemp?: string;
  observationTime?: string;
}

export function WeatherCurrent({
  temperature,
  feelsLike,
  condition,
  conditionIcon,
  maxTemp,
  minTemp,
  observationTime,
}: WeatherCurrentProps) {
  return (
    <div className="relative w-full rounded-xl bg-gradient-to-br from-muted/80 via-muted/50 to-muted/30 p-4 border border-border/40 shadow-xl overflow-hidden">
      <div className="absolute -right-4 -top-6 w-32 h-32 rounded-full bg-primary/10 blur-2xl pointer-events-none" />
      <div className="absolute -left-6 -bottom-6 w-28 h-28 rounded-full bg-primary/10 blur-2xl pointer-events-none" />
      <div className="relative z-10">
        <div className="flex items-start justify-between">
          <div className="min-w-0">
            <div className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-background/70 backdrop-blur-md border border-border/20 text-sm font-medium text-foreground mb-2">
              <span className="w-5 h-5 text-primary" style={{ fontVariationSettings: '"FILL" 1' }}>
                {Icons[conditionIcon as keyof typeof Icons] || Icons.cloud}
              </span>
              <span>{condition}</span>
            </div>
            <div className="flex items-baseline gap-2 flex-wrap">
              <span className="font-light text-[52px] leading-none text-foreground tracking-tighter">
                {temperature}<span className="text-2xl font-light text-muted-foreground">°C</span>
              </span>
              <div className="flex flex-col justify-end">
                <span className="text-sm text-muted-foreground font-medium">体感 {feelsLike}°C</span>
                {maxTemp && minTemp && (
                  <span className="font-mono text-[11px] text-primary/70">
                    ↑ {maxTemp}° / ↓ {minTemp}°
                  </span>
                )}
              </div>
            </div>
          </div>
          <div className="flex flex-col items-end shrink-0">
            <span
              className="w-14 h-14 text-primary drop-shadow-[0_0_16px_rgba(59,130,246,0.45)]"
              style={{ fontVariationSettings: '"FILL" 1' }}
            >
              {Icons[conditionIcon as keyof typeof Icons] || Icons.cloud}
            </span>
            {observationTime && (
              <span className="font-mono text-[11px] text-muted-foreground mt-1">观测: {observationTime}</span>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}