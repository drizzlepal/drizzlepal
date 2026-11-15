"use client";

import { ThroughputCard } from "./throughput-card";

interface ThroughputRowProps {
  operations: Array<{ id: string }>;
  rps: number;
  counts: number[];
  anchorHour: number;
}

/** 并发吞吐。 */
export function ThroughputRow({ operations, rps, counts, anchorHour }: ThroughputRowProps) {
  return (
    <div className="tel-panel flex flex-col gap-2 p-4">
      <header className="flex items-center justify-between gap-3">
        <h2 className="tel-mono flex items-center gap-2 text-sm font-semibold uppercase tracking-[0.08em] text-tel-text">
          并发吞吐
        </h2>
        <span className="tel-label">THROUGHPUT</span>
      </header>
      <div className="flex flex-col gap-1.5">
        <ThroughputCard label="每秒请求数" value={rps.toFixed(1)} unit="req/s" tone="text-tel-cyan" />
        <ThroughputCard label="窗口操作总量" value={operations.length.toLocaleString("en-US")} unit="条" tone="text-tel-violet" />
        <ThroughputCard label="峰值小时" value={`${counts[anchorHour]}`} unit="条/小时" tone="text-tel-emerald" />
      </div>
      <p className="tel-label mt-auto text-[0.6rem]">
        近似值：窗口内追踪日志条数 ÷ 窗口跨度秒数
      </p>
    </div>
  );
}
