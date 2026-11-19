"use client";

import { Button } from "@workspace/ui/components/button";
import { Icons } from "./icons";

interface WeatherHeaderProps {
  city: string;
  country?: string;
  region?: string;
  latitude?: string;
  longitude?: string;
  onRefresh: () => void;
  cached?: boolean;
}

export function WeatherHeader({
  city,
  country,
  region,
  latitude,
  longitude,
  onRefresh,
  cached,
}: WeatherHeaderProps) {
  return (
    <header className="relative z-10 px-4 pt-4 pb-2 border-b border-border/30">
      <div className="flex items-start justify-between gap-2">
        <div className="flex items-start gap-2.5 min-w-0">
          <div className="w-8 h-8 rounded-full bg-primary/15 flex items-center justify-center text-primary shrink-0 mt-0.5 ring-1 ring-primary/30">
            <span className="w-5 h-5">{Icons.near_me}</span>
          </div>
          <div className="flex flex-col min-w-0">
            <div className="flex items-center gap-1.5 cursor-pointer group">
              <span className="font-semibold text-base text-foreground truncate">{city}</span>
              <span className="w-5 h-5 text-muted-foreground group-hover:text-primary transition-colors shrink-0">
                {Icons.expand_more}
              </span>
            </div>
            <div className="flex items-center gap-2 mt-0.5 text-muted-foreground text-sm flex-wrap">
              {country && <span>{country}</span>}
              {region && country && <span className="w-1 h-1 rounded-full bg-border shrink-0" />}
              {region && <span>{region}</span>}
              {latitude && longitude && (
                <span className="font-mono text-[10px] text-primary/70 shrink-0">
                  lat: {parseFloat(latitude).toFixed(2)}, lon: {parseFloat(longitude).toFixed(2)}
                </span>
              )}
            </div>
          </div>
        </div>
        <div className="flex items-center gap-1 shrink-0">
          <Button
            onClick={onRefresh}
            variant="ghost"
            size="icon-sm"
            className="text-muted-foreground hover:text-primary"
            title="刷新气象数据"
            aria-label="刷新气象数据"
          >
            <span className="w-5 h-5">{Icons.sync}</span>
          </Button>
        </div>
      </div>
      <div className="flex items-center justify-between mt-2 pt-2 border-t border-border/20">
        <div className="flex items-center gap-1 text-muted-foreground text-xs flex-wrap">
          <span className="font-mono">wttr.in</span>
          <span className="w-1 h-1 rounded-full bg-border shrink-0" />
          <span className="font-mono">观测时段: {city}</span>
          {cached && (
            <span className="ml-1.5 inline-flex items-center gap-0.5 px-1.5 py-0.5 text-[9px] font-medium text-emerald-600 bg-emerald-50 rounded-full border border-emerald-200 dark:text-emerald-400 dark:bg-emerald-900/30 dark:border-emerald-800">
              <span className="w-1.5 h-1.5 rounded-full bg-emerald-500" />
              缓存
            </span>
          )}
        </div>
      </div>
    </header>
  );
}