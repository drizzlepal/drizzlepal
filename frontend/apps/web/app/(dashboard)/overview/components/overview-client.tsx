"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { startTransition } from "react";
import { Maximize2, Minimize2, Radio, RefreshCw, Signal } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import type {
  AuditRegionStat,
  AuditStats,
} from "@workspace/domains-audit/infrastructure";
import type { OperationLog, RuntimeLog } from "@workspace/domains-audit/domain";

const PERIODS = [
  { value: "1d", label: "今日实时" },
  { value: "7d", label: "近 7 天" },
  { value: "30d", label: "近 30 天" },
] as const;

type StreamOrigin = "OP" | "RUN";

interface StreamEntry {
  key: string;
  origin: StreamOrigin;
  occurredAt: string;
  operation?: OperationLog;
  runtime?: RuntimeLog;
}

function mergeStream(
  operations: OperationLog[],
  runtimeLogs: RuntimeLog[],
): StreamEntry[] {
  return [
    ...operations.map<StreamEntry>((operation) => ({
      key: `OP-${operation.id}`,
      origin: "OP",
      occurredAt: operation.occurredAt,
      operation,
    })),
    ...runtimeLogs.map<StreamEntry>((runtime) => ({
      key: `RUN-${runtime.id}`,
      origin: "RUN",
      occurredAt: runtime.occurredAt,
      runtime,
    })),
  ]
    .sort((a, b) => (a.occurredAt < b.occurredAt ? 1 : -1))
    .slice(0, 40);
}

function occurredAtText(value: string) {
  return value.replace("T", " ").slice(0, 19);
}

export function OverviewClient({
  initialStats,
  initialRegionStats,
  initialOperations,
  initialRuntimeLogs,
  initialPeriod,
}: {
  initialStats: AuditStats | null;
  initialRegionStats: AuditRegionStat[];
  initialOperations: OperationLog[];
  initialRuntimeLogs: RuntimeLog[];
  initialPeriod: string;
}) {
  const router = useRouter();
  const pathname = usePathname();

  const [period, setPeriod] = React.useState(initialPeriod);
  const [provinceFilter, setProvinceFilter] = React.useState("all");
  const [refreshing, setRefreshing] = React.useState(false);
  const [autoRefreshInterval, setAutoRefreshInterval] = React.useState<
    "off" | "5s" | "10s" | "30s"
  >("5s");
  const [isFullscreen, setIsFullscreen] = React.useState(false);

  React.useEffect(() => {
    let timer: ReturnType<typeof setInterval>;
    const start = () => {
      if (timer) clearInterval(timer);
      if (autoRefreshInterval !== "off") {
        const ms =
          autoRefreshInterval === "5s"
            ? 5000
            : autoRefreshInterval === "10s"
              ? 10000
              : 30000;
        timer = setInterval(() => {
          if (!refreshing) router.refresh();
        }, ms);
      }
    };
    start();
    return () => {
      if (timer) clearInterval(timer);
    };
  }, [autoRefreshInterval, refreshing, router]);

  const fullscreenRef = React.useRef<HTMLDivElement>(null);

  React.useEffect(() => {
    const onChange = () =>
      setIsFullscreen(document.fullscreenElement === fullscreenRef.current);
    document.addEventListener("fullscreenchange", onChange);
    return () => document.removeEventListener("fullscreenchange", onChange);
  }, []);

  const toggleFullscreen = () => {
    const el = fullscreenRef.current;
    if (!el) return;
    if (document.fullscreenElement === el) {
      document.exitFullscreen().catch(() => {});
    } else {
      el.requestFullscreen().catch(() => {});
    }
  };

  const INTERVAL_OPTS = [
    { value: "off", label: "关闭" },
    { value: "5s", label: "5 秒" },
    { value: "10s", label: "10 秒" },
    { value: "30s", label: "30 秒" },
  ] as const;

  const operations = React.useMemo(
    () => [...initialOperations],
    [initialOperations],
  );
  const runtimeLogs = React.useMemo(
    () => [...initialRuntimeLogs],
    [initialRuntimeLogs],
  );
  const stream = React.useMemo(
    () => mergeStream(operations, runtimeLogs),
    [operations, runtimeLogs],
  );

  const regionTotals = React.useMemo(
    () => ({
      operationCount: initialRegionStats.reduce(
        (s, r) => s + r.operationCount,
        0,
      ),
      uniqueIpCount: initialRegionStats.reduce(
        (s, r) => s + r.uniqueIpCount,
        0,
      ),
      errorCount: initialRegionStats.reduce((s, r) => s + r.errorCount, 0),
      provinces: new Set(initialRegionStats.map((r) => r.province)).size,
      cities: new Set(
        initialRegionStats.map((r) => `${r.province}|${r.city ?? ""}`),
      ).size,
    }),
    [initialRegionStats],
  );

  const topProvinces = React.useMemo(() => {
    const totals = new Map<string, number>();
    initialRegionStats.forEach((row) => {
      totals.set(
        row.province,
        (totals.get(row.province) ?? 0) + row.operationCount,
      );
    });
    return [...totals.entries()]
      .map(([province, operationCount]) => ({ province, operationCount }))
      .sort((a, b) => b.operationCount - a.operationCount)
      .slice(0, 6);
  }, [initialRegionStats]);
  const maxProvinceCount = topProvinces[0]?.operationCount ?? 0;

  const filteredRegions =
    provinceFilter === "all"
      ? initialRegionStats
      : initialRegionStats.filter((s) => s.province === provinceFilter);

  /* ===== 24h 流量波形：按 occurredAt 小时桶推导（真实数据，窗口内最近条目） ===== */
  const hourly = React.useMemo(() => {
    const counts = new Array(24).fill(0);
    const now =
      operations.reduce(
        (latest, op) => (op.occurredAt > latest ? op.occurredAt : latest),
        "",
      ) || new Date().toISOString();
    const anchor = new Date(now);
    const anchorHour = anchor.getUTCHours();
    for (const op of operations) {
      const t = new Date(op.occurredAt);
      const diffHour = Math.round((anchor.getTime() - t.getTime()) / 3_600_000);
      if (diffHour >= 0 && diffHour < 24) {
        // 桶下标：0 = 最旧的 23 小时前，23 = 当前小时
        counts[23 - diffHour] += 1;
      }
    }
    return { counts, anchorHour, now };
  }, [operations]);

  const maxHourly = Math.max(1, ...hourly.counts);

  const avgCostMs = React.useMemo(() => {
    const withCost = operations.filter((o) => typeof o.costMs === "number");
    if (withCost.length === 0) return null;
    return Math.round(
      withCost.reduce((s, o) => s + (o.costMs ?? 0), 0) / withCost.length,
    );
  }, [operations]);

  const auditSuccessRate = React.useMemo(() => {
    const total =
      (initialStats?.auditSuccessCount ?? 0) +
      (initialStats?.auditFailCount ?? 0);
    if (total === 0) return null;
    return Math.round(((initialStats?.auditSuccessCount ?? 0) / total) * 100);
  }, [initialStats]);

  /* ===== 并发吞吐：窗口内操作条数 / 窗口秒数（近似每秒请求数） ===== */
  const windowSeconds = React.useMemo(() => {
    if (!operations.length) return 1;
    const times = operations.map((o) => new Date(o.occurredAt).getTime());
    const spanSec = Math.max(
      1,
      Math.round((Math.max(...times) - Math.min(...times)) / 1000),
    );
    return spanSec;
  }, [operations]);
  const rps = React.useMemo(
    () => operations.length / windowSeconds,
    [operations, windowSeconds],
  );

  /* ===== 高频操作模块 TOP 5 ===== */
  const topModules = React.useMemo(() => {
    const totals = new Map<string, { count: number; fail: number }>();
    operations.forEach((o) => {
      const key = `${o.module ?? "未知"}`;
      const cur = totals.get(key) ?? { count: 0, fail: 0 };
      cur.count += 1;
      if (o.result === "FAIL") cur.fail += 1;
      totals.set(key, cur);
    });
    return [...totals.entries()]
      .map(([module, stat]) => ({ module, ...stat }))
      .sort((a, b) => b.count - a.count)
      .slice(0, 5);
  }, [operations]);
  const maxModuleCount = topModules[0]?.count ?? 0;

  /* ===== 运行健康：按等级分布 ===== */
  const levelStats = React.useMemo(() => {
    const map = new Map<string, number>();
    runtimeLogs.forEach((r) => {
      map.set(r.level, (map.get(r.level) ?? 0) + 1);
    });
    return map;
  }, [runtimeLogs]);
  const runtimeTotal = runtimeLogs.length;

  const handleRefresh = async () => {
    setRefreshing(true);
    try {
      router.refresh();
      toast.success("遥测数据已刷新");
    } catch {
      toast.error("刷新失败");
    } finally {
      setRefreshing(false);
    }
  };

  const updatePeriod = (next: string) => {
    setPeriod(next);
    startTransition(() => {
      router.replace(`${pathname}?period=${next}`, { scroll: false });
    });
  };

  const kpis = [
    {
      label: "今日操作",
      value: initialStats?.operationTotal,
      tone: "text-tel-text",
      dot: "text-tel-cyan",
    },
    {
      label: "审计成功",
      value: initialStats?.auditSuccessCount,
      tone: "text-tel-emerald",
      dot: "text-tel-emerald",
    },
    {
      label: "审计失败",
      value: initialStats?.auditFailCount,
      tone: "text-tel-coral",
      dot: "text-tel-coral",
    },
    {
      label: "运行错误",
      value: initialStats?.runtimeErrorCount,
      tone: "text-tel-coral",
      dot: "text-tel-amber",
    },
    {
      label: "独立 IP·窗口",
      value: regionTotals.uniqueIpCount,
      tone: "text-tel-cyan",
      dot: "text-tel-cyan",
    },
  ];

  return (
    <div
      ref={fullscreenRef}
      className="tel-scope grid h-full min-h-0 gap-4 p-4 text-tel-text overflow-hidden"
      style={{ gridTemplateRows: "auto auto 1fr auto" }}
    >
      {/* ===== 控制台顶栏 ===== */}
      <div className="tel-panel flex flex-wrap items-center gap-x-6 gap-y-2 px-4 py-2.5">
        <span className="tel-mono text-sm font-bold tracking-[0.08em] text-tel-cyan">
          DRIZZLEPAL <span className="text-tel-faint">{"//"}</span> 站长指挥台
        </span>
        <span className="tel-label hidden lg:inline">TELEMETRY_CONSOLE</span>
        <div className="ml-auto flex items-center gap-2">
          {PERIODS.map((p) => (
            <button
              key={p.value}
              type="button"
              onClick={() => updatePeriod(p.value)}
              className={`tel-mono border px-2.5 py-1 text-xs transition-colors ${
                period === p.value
                  ? "border-tel-cyan bg-tel-cyan text-[#0a0d14]"
                  : "border-tel-border-tinted text-tel-cyan hover:bg-tel-cyan/10"
              }`}
            >
              {p.label}
            </button>
          ))}
          <button
            type="button"
            onClick={handleRefresh}
            disabled={refreshing}
            className="flex items-center gap-1.5 tel-mono border border-tel-border-tinted px-2.5 py-1 text-xs text-tel-cyan transition-colors hover:bg-tel-cyan/10 disabled:opacity-50"
          >
            <RefreshCw
              className={`size-3 ${refreshing ? "animate-spin" : ""}`}
            />
            {refreshing ? "SYNCING" : "REFRESH"}
          </button>
          <select
            value={autoRefreshInterval}
            onChange={(e) =>
              setAutoRefreshInterval(
                e.target.value as typeof autoRefreshInterval,
              )
            }
            disabled={refreshing}
            className="tel-mono border border-tel-border-tinted bg-tel-surface-inset px-2 py-1 text-xs text-tel-text focus:outline-none focus:border-tel-cyan"
          >
            {INTERVAL_OPTS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
          <button
            type="button"
            onClick={toggleFullscreen}
            className="tel-mono border border-tel-border-tinted px-2.5 py-1 text-xs text-tel-cyan transition-colors hover:bg-tel-cyan/10"
            title="全屏"
          >
            {isFullscreen ? (
              <Minimize2 className="size-3" />
            ) : (
              <Maximize2 className="size-3" />
            )}
          </button>
        </div>
      </div>

      {/* ===== KPI 遥测带 ===== */}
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

      {/* ===== 主内容区域（grid 填充剩余高度，不滚动，内容自然撑开） ===== */}
      <div
        className="grid h-full min-h-0 gap-3"
        style={{ gridTemplateRows: "1fr auto" }}
      >
        {/* ===== 主遥测网格 ===== */}
        <div className="grid min-h-0 grid-cols-1 gap-3 xl:grid-cols-12">
          {/* 左 8：地域分布（雷达 + Top 横条 + 明细表） */}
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
              <GeoRadar
                data={topProvinces}
                total={regionTotals.operationCount}
              />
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

          {/* 右 4：登录健康 + 运行健康 + 实时事件流 */}
          <div
            className="grid min-h-0 gap-3 xl:col-span-4"
            style={{ gridTemplateRows: "auto auto 1fr" }}
          >
            {/* 登录健康环形 */}
            <section className="tel-panel flex items-center gap-5 p-4">
              <HealthRing percentage={auditSuccessRate} />
              <div className="min-w-0 flex-1 space-y-1.5">
                <h3 className="tel-mono text-xs font-semibold uppercase tracking-[0.08em] text-tel-text">
                  登录健康
                </h3>
                <MetricRow
                  label="覆盖省市"
                  value={`${regionTotals.provinces} 省 / ${regionTotals.cities} 市`}
                />
                <MetricRow
                  label="平均耗时"
                  value={avgCostMs === null ? "--" : `${avgCostMs} ms`}
                />
                <MetricRow
                  label="窗口失败操作"
                  value={regionTotals.errorCount.toLocaleString("en-US")}
                />
              </div>
            </section>

            {/* 运行健康等级分布 */}
            <section
              className="tel-panel grid min-h-[16rem] gap-3 p-4"
              style={{ gridTemplateRows: "auto 1fr auto" }}
            >
              <header className="flex items-center justify-between gap-3 mb-2">
                <h3 className="tel-mono text-xs font-semibold uppercase tracking-[0.08em] text-tel-text">
                  运行健康
                </h3>
                <span className="tel-metric text-xs text-tel-text">
                  {runtimeTotal}
                </span>
              </header>
              <div className="space-y-2 overflow-hidden min-h-0">
                {runtimeTotal === 0 ? (
                  <p className="tel-mono py-6 text-center text-xs text-tel-faint">
                    暂无系统日志
                  </p>
                ) : (
                  <>
                    <HealthLevelRow
                      level="ERROR"
                      count={levelStats.get("ERROR") ?? 0}
                      tone="text-tel-coral"
                    />
                    <HealthLevelRow
                      level="WARN"
                      count={levelStats.get("WARN") ?? 0}
                      tone="text-tel-amber"
                    />
                    <HealthLevelRow
                      level="INFO"
                      count={levelStats.get("INFO") ?? 0}
                      tone="text-tel-emerald"
                    />
                  </>
                )}
              </div>
              <div className="mt-2 pt-2 border-t border-white/5">
                <p className="tel-label text-[0.6rem]">RECENT ERRORS</p>
                {runtimeTotal === 0 ? null : (
                  <ul className="space-y-1">
                    {runtimeLogs
                      .filter((r) => r.level === "ERROR")
                      .slice(0, 3)
                      .map((r) => (
                        <li
                          key={r.id}
                          className="tel-mono text-xs text-tel-faint truncate"
                        >
                          {r.logger ?? "-"} · {r.message}
                        </li>
                      ))}
                  </ul>
                )}
              </div>
            </section>

            {/* 实时事件流终端 */}
            <section
              className="tel-panel grid min-h-0 gap-3 p-4"
              style={{ gridTemplateRows: "auto 1fr auto" }}
            >
              <header className="flex items-center justify-between gap-3 pb-3">
                <h2 className="tel-mono flex items-center gap-2 text-sm font-semibold uppercase tracking-[0.08em] text-tel-text">
                  <Radio className="size-3.5 text-tel-cyan" aria-hidden />
                  实时事件流
                </h2>
                <span className="flex items-center gap-1.5 tel-label text-tel-emerald">
                  <span className="tel-dot bg-tel-emerald text-tel-emerald" />
                  STREAMING
                </span>
              </header>
              <div className="tel-inset min-h-0 overflow-y-auto rounded-sm p-2">
                {stream.length === 0 ? (
                  <p className="tel-mono py-6 text-center text-xs text-tel-faint">
                    暂无事件
                  </p>
                ) : null}
                {stream.map((entry) => (
                  <StreamRow key={entry.key} entry={entry} />
                ))}
              </div>
              <p className="tel-label pt-2 text-right">
                BUFFER {stream.length}/40 · CLEAR VIA 日志管理
              </p>
            </section>
          </div>
        </div>

        {/* ===== 底遥测行：24h 波形 + 并发吞吐 + 高频模块 TOP5 ===== */}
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
      </div>
    </div>
  );
}

/* ---------- 子组件 ---------- */

function FilterChip({
  active,
  label,
  onClick,
}: {
  active: boolean;
  label: string;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`tel-mono border px-2 py-0.5 text-xs transition-colors ${
        active
          ? "border-tel-cyan bg-tel-cyan/15 text-tel-cyan"
          : "border-tel-border text-tel-muted hover:border-tel-border-tinted hover:text-tel-cyan"
      }`}
    >
      {label}
    </button>
  );
}

function MetricRow({
  label,
  value,
}: {
  label: string;
  value: string | number;
}) {
  return (
    <div className="flex items-baseline justify-between gap-3">
      <span className="tel-label">{label}</span>
      <span className="tel-mono truncate text-xs text-tel-text">{value}</span>
    </div>
  );
}

function HealthRing({ percentage }: { percentage: number | null }) {
  const value = percentage ?? 0;
  const stroke =
    percentage === null
      ? "var(--tel-border)"
      : value >= 95
        ? "var(--tel-emerald)"
        : value >= 80
          ? "var(--tel-cyan)"
          : "var(--tel-amber)";
  return (
    <div className="relative size-24 shrink-0">
      <svg viewBox="0 0 36 36" className="size-full -rotate-90">
        <circle
          cx="18"
          cy="18"
          r="15.9155"
          fill="none"
          stroke="var(--tel-border)"
          strokeWidth="2.5"
        />
        <circle
          cx="18"
          cy="18"
          r="15.9155"
          fill="none"
          stroke={stroke}
          strokeWidth="2.5"
          strokeLinecap="butt"
          pathLength={100}
          strokeDasharray={`${value} 100`}
        />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center">
        <span className="tel-metric text-2xl text-tel-text">
          {percentage === null ? "--" : `${value}%`}
        </span>
        <span className="tel-label">SUCCESS</span>
      </div>
    </div>
  );
}

/** 访客地域雷达：省份 Top6 作为轴，操作量为半径，真实数据驱动多边形。 */
function GeoRadar({
  data,
  total,
}: {
  data: { province: string; operationCount: number }[];
  total: number;
}) {
  const cx = 100;
  const cy = 100;
  const r = 66;
  const max = Math.max(1, ...data.map((d) => d.operationCount));
  const n = Math.max(data.length, 1);

  return (
    <div className="relative size-[13rem] shrink-0">
      <svg viewBox="0 0 200 200" className="size-full">
        {/* 外圈参考圆 */}
        <circle
          cx={cx}
          cy={cy}
          r={r}
          fill="none"
          stroke="var(--tel-border)"
          strokeWidth="1"
        />
        {/* 轴线与刻度标签 */}
        {data.map((d, i) => {
          const angle = (-Math.PI / 2 + (i / n) * 2 * Math.PI) as number;
          const x2 = cx + r * Math.cos(angle);
          const y2 = cy + r * Math.sin(angle);
          const lx = cx + (r + 10) * Math.cos(angle);
          const ly = cy + (r + 10) * Math.sin(angle);
          const ta =
            angle > Math.PI / 2 && angle < (3 * Math.PI) / 2 ? "end" : "start";
          return (
            <g key={d.province}>
              <line
                x1={cx}
                y1={cy}
                x2={x2}
                y2={y2}
                stroke="var(--tel-border)"
                strokeWidth="1"
              />
              <text
                x={lx}
                y={ly}
                fontFamily="ui-monospace, monospace"
                fontSize="8"
                fill="var(--tel-text-faint)"
                textAnchor={ta}
                dominantBaseline="middle"
              >
                {d.province}
              </text>
            </g>
          );
        })}
        {/* 数据多边形 */}
        {data.length > 0 && (
          <polygon
            points={data
              .map((d, i) => {
                const angle = (-Math.PI / 2 + (i / n) * 2 * Math.PI) as number;
                const radius = (d.operationCount / max) * r;
                return `${cx + radius * Math.cos(angle)},${cy + radius * Math.sin(angle)}`;
              })
              .join(" ")}
            fill="var(--tel-cyan)"
            fillOpacity="0.18"
            stroke="var(--tel-cyan)"
            strokeWidth="1.5"
          />
        )}
        {/* 中心总数 */}
        <text
          x={cx}
          y={cy + 3}
          fontFamily="ui-monospace, monospace"
          fontSize="11"
          fontWeight="700"
          fill="var(--tel-text)"
          textAnchor="middle"
        >
          {total.toLocaleString("en-US")}
        </text>
      </svg>
      <p className="tel-label text-[0.6rem] text-center mt-1">
        省份 Top6 · 操作量雷达
      </p>
    </div>
  );
}

/** 24h 流量波形：小时桶面积图，标注峰值与当前小时。 */
function HourlyWaveform({
  counts,
  anchorHour,
  max,
}: {
  counts: number[];
  anchorHour: number;
  max: number;
}) {
  const w = 260;
  const h = 100;
  const padding = 14;
  const plotW = w - padding * 2;
  const plotH = h - padding * 2 - 10;
  const step = plotW / 23;

  const points = counts
    .map((c, i) => {
      const x = padding + i * step;
      const y = h - padding - (c / max) * plotH;
      return `${x},${y}`;
    })
    .join(" ");

  const areaPoints = `L ${padding},${h - padding} L ${padding + 23 * step},${h - padding}`;

  const peakIdx = counts.indexOf(max);
  const peakX = padding + peakIdx * step;
  const peakY = h - padding - (max / max) * plotH;

  return (
    <div className="relative w-full h-[10rem]">
      <svg viewBox={`0 0 ${w} ${h}`} className="size-full">
        <polyline
          points={
            padding + "," + (h - padding) + " " + points + " " + areaPoints
          }
          fill="var(--tel-cyan)"
          fillOpacity="0.12"
          stroke="none"
        />
        <polyline
          points={points}
          fill="none"
          stroke="var(--tel-cyan)"
          strokeWidth="1.5"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        {(counts[anchorHour] ?? 0) > 0 && (
          <circle
            cx={padding + anchorHour * step}
            cy={h - padding - ((counts[anchorHour] ?? 0) / max) * plotH}
            r="3"
            fill="var(--tel-cyan)"
            className="tel-glow-cyan"
          />
        )}
        <circle
          cx={peakX}
          cy={peakY}
          r="3"
          fill="var(--tel-violet)"
          className="tel-glow-violet"
        />
      </svg>
      <div className="mt-2 flex justify-between text-[0.625rem] text-tel-faint">
        <span>0 h</span>
        <span>24 h</span>
      </div>
      <p className="absolute bottom-1 left-1 tel-mono text-xs text-tel-text">
        峰值 {max} 条/小时 · 当前 {counts[anchorHour]} 条
      </p>
    </div>
  );
}

function ThroughputCard({
  label,
  value,
  unit,
  tone,
}: {
  label: string;
  value: string;
  unit: string;
  tone: string;
}) {
  return (
    <div className="tel-panel p-3">
      <span className="tel-label">{label}</span>
      <div className={`tel-metric text-2xl leading-none ${tone}`}>{value}</div>
      <span className="tel-label text-[0.6rem]">{unit}</span>
    </div>
  );
}

function HealthLevelRow({
  level,
  count,
  tone,
}: {
  level: string;
  count: number;
  tone: string;
}) {
  return (
    <div className="flex items-baseline justify-between gap-2">
      <span className="tel-label">{level}</span>
      <span className={`tel-mono text-xs ${tone}`}>{count}</span>
    </div>
  );
}

/** 终端式单条事件行（追踪日志 / 系统日志）。 */
function StreamRow({ entry }: { entry: StreamEntry }) {
  if (entry.operation) {
    const operation = entry.operation;
    const failed = operation.result === "FAIL";
    return (
      <div className="flex items-baseline gap-2 rounded-sm px-1.5 py-1 hover:bg-tel-cyan/5">
        <span className="tel-mono shrink-0 text-xs text-tel-faint">
          [{occurredAtText(entry.occurredAt)}]
        </span>
        <span
          className={`tel-mono shrink-0 text-xs font-bold ${failed ? "text-tel-coral" : "text-tel-emerald"}`}
        >
          {failed ? "401" : "200"}
        </span>
        <span className="tel-mono shrink-0 text-xs uppercase text-tel-cyan">
          {operation.method}
        </span>
        <span className="tel-mono w-0 flex-1 truncate text-xs text-tel-text">
          {operation.path ?? "-"}
        </span>
        <span className="tel-mono hidden shrink-0 text-xs text-tel-text-muted md:inline">
          {operation.username ?? "-"}
        </span>
      </div>
    );
  }
  const runtime = entry.runtime!;
  const isError = runtime.level === "ERROR";
  return (
    <div className="flex items-baseline gap-2 rounded-sm px-1.5 py-1 hover:bg-tel-cyan/5">
      <span className="tel-mono shrink-0 text-xs text-tel-faint">
        [{occurredAtText(entry.occurredAt)}]
      </span>
      <span
        className={`tel-mono shrink-0 text-xs font-bold ${isError ? "text-tel-coral" : "text-tel-amber"}`}
      >
        {isError ? "ERROR" : "WARN"}
      </span>
      <span className="tel-mono w-0 flex-1 truncate text-xs text-tel-text">
        <span className="text-tel-violet">{runtime.logger ?? "-"}</span> ·{" "}
        {runtime.message}
      </span>
    </div>
  );
}
