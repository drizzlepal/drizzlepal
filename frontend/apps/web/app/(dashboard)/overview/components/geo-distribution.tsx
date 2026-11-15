"use client";

import { Signal } from "lucide-react";

import type { AuditRegionStat } from "@workspace/domains-audit/infrastructure";

import { GeoRadar } from "./geo-radar";
import { FilterChip } from "./filter-chip";

interface GeoDistributionProps {
  topProvinces: { province: string; operationCount: number }[];
  regionTotals: {
    operationCount: number;
    uniqueIpCount: number;
    provinces: number;
    cities: number;
  };
  maxProvinceCount: number;
  filteredRegions: AuditRegionStat[];
  provinceFilter: string;
  setProvinceFilter: (next: string) => void;
}

/** 访客地域分布：雷达 + Top 横条 + 明细表 + 省份筛选。 */
export function GeoDistribution({
  topProvinces,
  regionTotals,
  maxProvinceCount,
  filteredRegions,
  provinceFilter,
  setProvinceFilter,
}: GeoDistributionProps) {
  return (
    <section
      className="tel-panel grid min-h-0 gap-4 p-4 xl:col-span-8"
      style={{ gridTemplateRows: "auto auto 1fr auto" }}
    >
      <header className="flex items-center justify-between gap-3">
        <h2 className="tel-mono flex items-center gap-2 text-sm font-semibold uppercase tracking-[0.08em] text-tel-text">
          <Signal className="size-3.5 text-tel-cyan" aria-hidden />
          访客地域分布
        </h2>
        <span className="tel-label">GEO_DISTRIBUTION</span>
      </header>

      <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
        <GeoRadar data={topProvinces} total={regionTotals.operationCount} />
        <div
          className="min-w-0 flex-1 space-y-2"
          style={{ minWidth: "18rem" }}
        >
          {topProvinces.length === 0 && (
            <p className="tel-mono py-4 text-center text-xs text-tel-faint">
              当前窗口暂无已解析地域数据（内网采集 IP 不参与解析）
            </p>
          )}
          {topProvinces.map((item, index) => (
            <div key={item.province} className="flex items-center gap-3">
              <span className="tel-mono w-8 text-right text-xs text-tel-faint">
                {String(index + 1).padStart(2, "0")}
              </span>
              <span className="tel-mono w-28 truncate text-xs text-tel-text">
                {item.province}
              </span>
              <div className="h-3 flex-1 overflow-hidden rounded-sm bg-white/5">
                <div
                  className="h-full rounded-sm bg-gradient-to-r from-tel-cyan/70 to-tel-cyan/20"
                  style={{
                    width: `${Math.max(
                      3,
                      (item.operationCount / maxProvinceCount) * 100,
                    )}%`,
                  }}
                />
              </div>
              <span className="tel-metric w-20 text-right text-sm text-tel-cyan">
                {item.operationCount.toLocaleString("en-US")}
              </span>
            </div>
          ))}
        </div>
      </div>

      {/* 城市/省明细表 */}
      <div className="tel-inset overflow-x-auto overflow-y-auto rounded-sm min-h-0">
        <table className="w-full text-left text-xs">
          <thead>
            <tr className="border-b border-tel-border">
              <th className="tel-label px-3 py-2 font-medium">省份</th>
              <th className="tel-label px-3 py-2 font-medium">城市</th>
              <th className="tel-label px-3 py-2 text-right font-medium">
                操作
              </th>
              <th className="tel-label px-3 py-2 text-right font-medium">
                审计
              </th>
              <th className="tel-label px-3 py-2 text-right font-medium">
                IP
              </th>
              <th className="tel-label px-3 py-2 text-right font-medium">
                失败
              </th>
            </tr>
          </thead>
          <tbody>
            {filteredRegions.length === 0 ? (
              <tr>
                <td
                  colSpan={6}
                  className="tel-mono px-3 py-4 text-center text-tel-faint"
                >
                  暂无地域数据
                </td>
              </tr>
            ) : null}
            {filteredRegions.slice(0, 12).map((stat) => (
              <tr
                key={`${stat.province}-${stat.city ?? ""}`}
                className="border-b border-white/5 last:border-0"
              >
                <td className="tel-mono px-3 py-1.5 text-tel-text">
                  {stat.province}
                </td>
                <td className="tel-mono px-3 py-1.5 text-tel-text">
                  {stat.city ?? "—"}
                </td>
                <td className="tel-mono px-3 py-1.5 text-right tabular-nums text-tel-cyan">
                  {stat.operationCount}
                </td>
                <td className="tel-mono px-3 py-1.5 text-right tabular-nums text-tel-violet">
                  {stat.auditCount}
                </td>
                <td className="tel-mono px-3 py-1.5 text-right tabular-nums text-tel-text-muted">
                  {stat.uniqueIpCount}
                </td>
                <td className="tel-mono px-3 py-1.5 text-right tabular-nums text-tel-coral">
                  {stat.errorCount}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* 省份筛选 */}
      <div className="mt-auto flex flex-wrap items-center gap-1.5">
        <span className="tel-label mr-1">PROVINCE_FILTER</span>
        <FilterChip
          active={provinceFilter === "all"}
          label="全部"
          onClick={() => setProvinceFilter("all")}
        />
        {topProvinces.map((p) => (
          <FilterChip
            key={p.province}
            active={provinceFilter === p.province}
            label={p.province.replace(/[省市]$/, "")}
            onClick={() => setProvinceFilter(p.province)}
          />
        ))}
      </div>
    </section>
  );
}
