"use client";

import { HourlyWaveform } from "./hourly-waveform";

interface HourlyRowProps {
  counts: number[];
  anchorHour: number;
  max: number;
}

/** 24h 流量波形。 */
export function HourlyRow({ counts, anchorHour, max }: HourlyRowProps) {
  return (
    <div className="tel-panel flex flex-col gap-2 p-4">
      <header className="flex items-center justify-between gap-3">
        <h2 className="tel-mono flex items-center gap-2 text-sm font-semibold uppercase tracking-[0.08em] text-tel-text">
          24h 流量波形
        </h2>
        <span className="tel-label">HOURLY_TRAFFIC</span>
      </header>
      <HourlyWaveform counts={counts} anchorHour={anchorHour} max={max} />
      <p className="tel-label mt-auto text-[0.6rem]">
        波形基于追踪日志 occurredAt 时间戳推导（过去 24h 窗口内条目）
      </p>
    </div>
  );
}
