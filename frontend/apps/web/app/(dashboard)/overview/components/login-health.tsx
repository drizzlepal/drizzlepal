"use client";

import { HealthRing } from "./health-ring";
import { MetricRow } from "./metric-row";

interface LoginHealthProps {
  percentage: number | null;
  provinces: number;
  cities: number;
  avgCostMs: number | null;
  errorCount: number;
}

/** 登录健康环形 + 关键指标。 */
export function LoginHealth({
  percentage,
  provinces,
  cities,
  avgCostMs,
  errorCount,
}: LoginHealthProps) {
  return (
    <section className="tel-panel flex items-center gap-5 p-4">
      <HealthRing percentage={percentage} />
      <div className="min-w-0 flex-1 space-y-1.5">
        <h3 className="tel-mono text-xs font-semibold uppercase tracking-[0.08em] text-tel-text">
          登录健康
        </h3>
        <MetricRow
          label="覆盖省市"
          value={`${provinces} 省 / ${cities} 市`}
        />
        <MetricRow
          label="平均耗时"
          value={avgCostMs === null ? "--" : `${avgCostMs} ms`}
        />
        <MetricRow
          label="窗口失败操作"
          value={errorCount.toLocaleString("en-US")}
        />
      </div>
    </section>
  );
}
