"use client";

import { HourlyWaveform } from "./hourly-waveform";
import { ThroughputCard } from "./throughput-card";

interface HourlyData {
  counts: number[];
  anchorHour: number;
}

interface TopModule {
  module: string;
  count: number;
}

interface BottomRowProps {
  hourly: HourlyData;
  maxHourly: number;
  operations: Array<{ id: string }>;
  rps: number;
  topModules: TopModule[];
  maxModuleCount: number;
}

/** 底遥测行：24h 波形 + 并发吞吐 + 高频模块 TOP5。 */
export function BottomRow({
  hourly,
  maxHourly,
  operations,
  rps,
  topModules,
  maxModuleCount,
}: BottomRowProps) {
  return (
    <div className="grid grid-cols-1 gap-3 lg:grid-cols-12">
      {/* 24h 流量波形（左 6） */}
      <section className="tel-panel flex flex-col gap-3 p-4 lg:col-span-6">
        <header className="flex items-center justify-between gap-3">
          <h2 className="tel-mono flex items-center gap-2 text-sm font-semibold uppercase tracking-[0.08em] text-tel-text">
            24h 流量波形
          </h2>
          <span className="tel-label">HOURLY_TRAFFIC</span>
        </header>
        <HourlyWaveform
          counts={hourly.counts}
          anchorHour={hourly.anchorHour}
          max={maxHourly}
        />
        <p className="tel-label text-[0.6rem]">
          波形基于追踪日志 occurredAt 时间戳推导（过去 24h
          窗口内最近条目；内网 IP 及未解析记录不计入地域，但仍计入时序）
        </p>
      </section>

      {/* 并发吞吐（中 2） */}
      <section className="tel-panel flex flex-col gap-3 p-4 lg:col-span-2">
        <header className="flex items-center justify-between gap-3">
          <h2 className="tel-mono flex items-center gap-2 text-sm font-semibold uppercase tracking-[0.08em] text-tel-text">
            并发吞吐
          </h2>
          <span className="tel-label">THROUGHPUT</span>
        </header>
        <div className="space-y-4">
          <ThroughputCard
            label="每秒请求数"
            value={rps.toFixed(1)}
            unit="req/s"
            tone="text-tel-cyan"
          />
          <ThroughputCard
            label="窗口操作总量"
            value={operations.length.toLocaleString("en-US")}
            unit="条"
            tone="text-tel-violet"
          />
          <ThroughputCard
            label="峰值小时"
            value={`${hourly.counts[hourly.anchorHour]}`}
            unit="条/小时"
            tone="text-tel-emerald"
          />
        </div>
        <p className="tel-label text-[0.6rem]">
          近似值：窗口内追踪日志条数 ÷ 窗口跨度秒数；非真实并发连接数
        </p>
      </section>

      {/* 高频操作模块 TOP5（右 4） */}
      <section className="tel-panel flex flex-col gap-3 p-4 lg:col-span-4">
        <header className="flex items-center justify-between gap-3">
          <h2 className="tel-mono flex items-center gap-2 text-sm font-semibold uppercase tracking-[0.08em] text-tel-text">
            高频操作模块
          </h2>
          <span className="tel-label">TOP_MODULES</span>
        </header>
        <div className="space-y-3">
          {topModules.length === 0 ? (
            <p className="tel-mono py-6 text-center text-xs text-tel-faint">
              暂无操作模块数据
            </p>
          ) : (
            topModules.map((m, i) => (
              <div key={m.module} className="flex items-center gap-3">
                <span className="tel-mono w-8 text-right text-xs text-tel-faint">
                  {String(i + 1).padStart(2, "0")}
                </span>
                <span className="tel-mono w-20 truncate text-xs text-tel-text">
                  {m.module}
                </span>
                <div className="h-3 flex-1 overflow-hidden rounded-sm bg-white/5">
                  <div
                    className="h-full rounded-sm bg-gradient-to-r from-tel-violet/60 to-tel-violet/20"
                    style={{
                      width: `${Math.max(3, (m.count / maxModuleCount) * 100)}%`,
                    }}
                  />
                </div>
                <span className="tel-metric w-20 text-right text-sm text-tel-violet">
                  {m.count.toLocaleString("en-US")}
                </span>
              </div>
            ))
          )}
        </div>
      </section>
    </div>
  );
}
