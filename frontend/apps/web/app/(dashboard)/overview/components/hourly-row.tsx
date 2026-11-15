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
    <div className="tel-panel flex flex-col gap-3 p-4">
      <header className="flex items-center justify-between gap-3">
        <h2 className="tel-mono flex items-center gap-2 text-sm font-semibold uppercase tracking-[0.08em] text-tel-text">
          24h 流量波形
        </h2>
        <span className="tel-label">HOURLY_TRAFFIC</span>
      </header>
      <HourlyWaveform counts={counts} anchorHour={anchorHour} max={max} />
      <p className="tel-label text-[0.6rem]">
        波形基于追踪日志 occurredAt 时间戳推导（过去 24h 窗口内最近条目；内网 IP 及未解析记录不计入地域，但仍计入时序）
      </p>
    </div>
  );
}
