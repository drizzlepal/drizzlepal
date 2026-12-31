"use client";

import type { AuditStats } from "@workspace/domains-audit/infrastructure";

interface KpiCardProps {
  label: string;
  value: number | null | undefined;
  tone: string;
  dot: string;
  desc: string;
}

/** 单个 KPI 指标卡。 */
export function KpiCard({ label, value, tone, dot, desc }: KpiCardProps) {
  return (
    <div className="tel-panel tel-panel-hover px-4 py-3.5">
      <div className="flex items-center justify-between gap-2">
        <span className="tel-label">{label}</span>
        <span className={`tel-dot ${dot} bg-current`} />
      </div>
      <div className={`tel-metric mt-2 text-4xl leading-none ${tone}`}>
        {value === undefined || value === null ? "--" : value.toLocaleString("en-US")}
      </div>
      <p className="tel-mono mt-2 text-xs text-tel-faint">{desc}</p>
    </div>
  );
}

interface KpiStripProps {
  kpis: KpiCardProps[];
}

/** KPI 遥测带：今日操作、审计成功/失败、运行错误、独立 IP。 */
export function KpiStrip({ kpis }: KpiStripProps) {
  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-5">
      {kpis.map((kpi) => (
        <KpiCard key={kpi.label} {...kpi} />
      ))}
    </div>
  );
}

export function buildKpis(stats: AuditStats | null, regionTotals: { provinces: number; cities: number }): KpiCardProps[] {
  return [
    {
      label: "今日操作",
      value: stats?.operationTotal,
      tone: "text-tel-text",
      dot: "text-tel-cyan",
      desc: "",
    },
    {
      label: "审计成功",
      value: stats?.auditSuccessCount,
      tone: "text-tel-emerald",
      dot: "text-tel-emerald",
      desc: "",
    },
    {
      label: "审计失败",
      value: stats?.auditFailCount,
      tone: "text-tel-coral",
      dot: "text-tel-coral",
      desc: "",
    },
    {
      label: "运行错误",
      value: stats?.runtimeErrorCount,
      tone: "text-tel-coral",
      dot: "text-tel-amber",
      desc: "ERROR 级系统日志",
    },
    {
      label: "独立 IP·窗口",
      value: undefined,
      tone: "text-tel-cyan",
      dot: "text-tel-cyan",
      desc: `${regionTotals.provinces} 个省份来源`,
    },
  ];
}
