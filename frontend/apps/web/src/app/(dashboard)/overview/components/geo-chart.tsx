"use client";

import { useState } from "react";
import { Signal, Search, X, ChevronDown, ChevronUp } from "lucide-react";

import type { AuditRegionStat } from "@workspace/domains-audit/infrastructure";
import type { RegionIpStat } from "@workspace/domains-audit/application";

import { GeoRadar } from "./geo-radar";
import { FilterChip } from "./filter-chip";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import { Button } from "@workspace/ui/components/button";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { Badge } from "@workspace/ui/components/badge";

interface RegionStat extends AuditRegionStat {}

interface GeoChartProps {
  topProvinces: { province: string; operationCount: number }[];
  regionTotals: {
    operationCount: number;
    uniqueIpCount: number;
    provinces: number;
    cities: number;
  };
  maxProvinceCount: number;
  filteredRegions: RegionStat[];
  provinceFilter: string;
  setProvinceFilter: (next: string) => void;
}

/** 访客地域分布：雷达图 + Top 横条 + 明细表 + 省份筛选。 */
export function GeoChart({
  topProvinces,
  regionTotals,
  maxProvinceCount,
  filteredRegions,
  provinceFilter,
  setProvinceFilter,
}: GeoChartProps) {
  const [ipDialogOpen, setIpDialogOpen] = useState(false);
  const [selectedProvince, setSelectedProvince] = useState("");
  const [selectedCity, setSelectedCity] = useState("");
  const [ipKeyword, setIpKeyword] = useState("");
  const [ipPage, setIpPage] = useState(1);
  const [ipStats, setIpStats] = useState<{
    records: RegionIpStat[];
    total: number;
    page: number;
    size: number;
  }>({
    records: [],
    total: 0,
    page: 1,
    size: 20,
  });
  const [ipLoading, setIpLoading] = useState(false);

  const handleIpClick = async (province: string, city?: string) => {
    setSelectedProvince(province);
    setSelectedCity(city ?? "");
    setIpKeyword("");
    setIpPage(1);
    setIpDialogOpen(true);
    await fetchIpStats(province, city);
  };

  const fetchIpStats = async (province: string, city?: string) => {
    setIpLoading(true);
    try {
      const { fetchRegionIpStats } = await import("@/lib/client/apis/audit-api");
      const result = await fetchRegionIpStats({
        province,
        city: city || undefined,
        days: 7,
        keyword: ipKeyword || undefined,
        page: ipPage,
        size: 20,
      });
      setIpStats({
        records: result.records,
        total: result.total,
        page: result.page,
        size: result.size,
      });
    } catch (error) {
      console.error("Failed to fetch IP stats:", error);
    } finally {
      setIpLoading(false);
    }
  };

  const handleSearchChange = (value: string) => {
    setIpKeyword(value);
    setIpPage(1);
  };

  const handleSearch = async () => {
    await fetchIpStats(selectedProvince, selectedCity || undefined);
  };

  const handlePageChange = async (page: number) => {
    setIpPage(page);
    await fetchIpStats(selectedProvince, selectedCity || undefined);
  };

  return (
    <div
      className="tel-panel grid h-full min-h-0 gap-4 overflow-hidden p-4"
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
        <div className="min-w-0 flex-1 space-y-2" style={{ minWidth: "18rem" }}>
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
                    width: `${Math.max(3, (item.operationCount / maxProvinceCount) * 100)}%`,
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
              <th className="tel-label px-3 py-2 text-right font-medium cursor-pointer group">
                <div className="flex items-center justify-end gap-1">
                  IP
                  <ChevronDown className="size-3 text-tel-faint group-hover:text-tel-cyan transition-colors" />
                </div>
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
                className="border-b border-white/5 last:border-0 hover:bg-white/5 cursor-pointer"
                onClick={() =>
                  handleIpClick(stat.province, stat.city || undefined)
                }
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
                <td className="tel-mono px-3 py-1.5 text-right tabular-nums text-tel-text-muted underline decoration-dotted decoration-tel-cyan hover:decoration-solid">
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

      {/* IP 列表弹窗 */}
      <Dialog open={ipDialogOpen} onOpenChange={setIpDialogOpen}>
        <DialogContent className="max-w-6xl max-h-[90vh] sm:max-w-xl">
          <DialogHeader>
            <DialogTitle>
              {selectedProvince} {selectedCity ? `· ${selectedCity}` : ""} · IP
              列表 (Top 20)
            </DialogTitle>
          </DialogHeader>
          <div className="flex flex-col gap-4 p-4">
            {/* 搜索栏 */}
            <div className="flex gap-2">
              <Input
                placeholder="搜索 IP..."
                value={ipKeyword}
                onChange={(e) => handleSearchChange(e.target.value)}
                onKeyDown={(e) => e.key === "Enter" && handleSearch()}
                className="flex-1"
              />
              <Button onClick={handleSearch} disabled={ipLoading}>
                <Search className="size-4" />
                搜索
              </Button>
            </div>

            {/* IP 表格 */}
            <div className="overflow-auto max-h-[60vh]">
              <Table>
                <TableHeader>
                  <TableRow className="border-b border-tel-border">
                    <TableHead className="tel-label px-3 py-2 font-medium">
                      IP 地址
                    </TableHead>
                    <TableHead className="tel-label px-3 py-2 text-right font-medium">
                      操作
                    </TableHead>
                    <TableHead className="tel-label px-3 py-2 text-right font-medium">
                      审计
                    </TableHead>
                    <TableHead className="tel-label px-3 py-2 text-right font-medium">
                      失败
                    </TableHead>
                    <TableHead className="tel-label px-3 py-2 text-right font-medium">
                      最后活动
                    </TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {ipStats.records.length === 0 ? (
                    <TableRow>
                      <TableCell
                        colSpan={5}
                        className="tel-mono px-3 py-4 text-center text-tel-faint"
                      >
                        {ipLoading ? "加载中..." : "暂无 IP 数据"}
                      </TableCell>
                    </TableRow>
                  ) : (
                    ipStats.records.map((ipStat) => (
                      <TableRow
                        key={ipStat.ip}
                        className="border-b border-white/5 last:border-0"
                      >
                        <TableCell className="tel-mono px-3 py-2 text-tel-text font-mono">
                          {ipStat.ip}
                        </TableCell>
                        <TableCell className="tel-mono px-3 py-2 text-right tabular-nums text-tel-cyan">
                          {ipStat.operationCount}
                        </TableCell>
                        <TableCell className="tel-mono px-3 py-2 text-right tabular-nums text-tel-violet">
                          {ipStat.auditCount}
                        </TableCell>
                        <TableCell className="tel-mono px-3 py-2 text-right tabular-nums text-tel-coral">
                          {ipStat.errorCount}
                        </TableCell>
                        <TableCell className="tel-mono px-3 py-2 text-right tabular-nums text-tel-faint text-xs">
                          {ipStat.lastOccurredAt
                            ? new Date(ipStat.lastOccurredAt).toLocaleString()
                            : "—"}
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </div>

            {/* 分页 */}
            {ipStats.total > 0 && (
              <div className="flex items-center justify-between">
                <span className="tel-mono text-xs text-tel-faint">
                  共 {ipStats.total} 个 IP，第 {ipStats.page} 页 / 共{" "}
                  {Math.ceil(ipStats.total / ipStats.size)} 页
                </span>
                <div className="flex items-center gap-1">
                  <Button
                    variant="ghost"
                    size="icon"
                    onClick={() => handlePageChange(ipStats.page - 1)}
                    disabled={ipStats.page <= 1 || ipLoading}
                  >
                    <ChevronUp className="size-4" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon"
                    onClick={() => handlePageChange(ipStats.page + 1)}
                    disabled={
                      ipStats.page >= Math.ceil(ipStats.total / ipStats.size) ||
                      ipLoading
                    }
                  >
                    <ChevronDown className="size-4" />
                  </Button>
                </div>
              </div>
            )}
          </div>
        </DialogContent>
      </Dialog>
    </div>
  );
}
