"use client";

import type { AuditStats } from "@workspace/domains-audit/infrastructure";

interface KpiProps {
  label: string;
  value: number | null | undefined;
  tone: string;
  dot: string;
}

interface KpiStripProps {
  kpis: KpiProps[];
  regionTotals: {
    provinces: number;
    cities: number;
  };
}

/** KPI 遥测带：今日操作、审计成功/失败、运行错误、独立 IP。 */
export function KpiStrip({ kpis, regionTotals }: KpiStripProps) {
  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-5">
      {kpis.map((kpi) => (
        <div
          key={kpi.label}
          className="tel-panel tel-panel-hover px-4 py-3.5"
        >
          <div className="flex items-center justify-between gap-2">
            <span className="tel-label">{kpi.label}</span>
            <span className={`tel-dot ${kpi.dot} bg-current`} />
          </div>
          <div
            className={`tel-metric mt-2 text-4xl leading-none ${kpi.tone}`}
          >
            {kpi.value === undefined || kpi.value === null
              ? "--"
              : kpi.value.toLocaleString("en-US")}
          </div>
          <p className="tel-mono mt-2 text-xs text-tel-faint">
            {kpi.label === "独立 IP·窗口"
              ? `${regionTotals.provinces} 个省份来源`
              : kpi.label === "运行错误"
                ? "ERROR 级系统日志"
                : ""}
          </p>
        </div>
      ))}
    </div>
  );
}

export function buildKpis(stats: AuditStats | null): KpiProps[] {
  return [
    {
      label: "今日操作",
      value: stats?.operationTotal,
      tone: "text-tel-text",
      dot: "text-tel-cyan",
    },
    {
      label: "审计成功",
      value: stats?.auditSuccessCount,
      tone: "text-tel-emerald",
      dot: "text-tel-emerald",
    },
    {
      label: "审计失败",
      value: stats?.auditFailCount,
      tone: "text-tel-coral",
      dot: "text-tel-coral",
    },
    {
      label: "运行错误",
      value: stats?.runtimeErrorCount,
      tone: "text-tel-coral",
      dot: "text-tel-amber",
    },
    {
      label: "独立 IP·窗口",
      value: undefined, // 由 regionTotals.uniqueIpCount 填充
      tone: "text-tel-cyan",
      dot: "text-tel-cyan",
    },
  ];
}
