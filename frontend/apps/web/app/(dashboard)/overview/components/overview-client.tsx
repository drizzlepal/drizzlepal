"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { startTransition } from "react";
import { toast } from "@workspace/ui/lib/sonner";
import type {
  AuditRegionStat,
  AuditStats,
} from "@workspace/domains-audit/infrastructure";
import type { OperationLog, RuntimeLog } from "@workspace/domains-audit/domain";
import { auditPollingApi } from "@workspace/domains-audit/infrastructure";
import type { AuditPollingApi } from "@workspace/domains-audit/infrastructure";

import { ConsoleTopBar } from "./console-top-bar";
import { KpiStrip, buildKpis } from "./kpi-strip";
import { GeoChart } from "./geo-chart";
import { LoginHealth } from "./login-health";
import { RuntimeHealth } from "./runtime-health";
import { StreamTerminal } from "./stream-terminal";
import { HourlyRow } from "./hourly-row";
import { ThroughputRow } from "./throughput-row";
import { TopModulesRow } from "./top-modules-row";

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

export function OverviewClient({
  initialStats,
  initialRegionStats,
  initialOperations,
  initialRuntimeLogs,
  initialPeriod,
  pollingApi = auditPollingApi,
}: {
  initialStats: AuditStats | null;
  initialRegionStats: AuditRegionStat[];
  initialOperations: OperationLog[];
  initialRuntimeLogs: RuntimeLog[];
  initialPeriod: string;
  pollingApi?: AuditPollingApi;
}) {
  const router = useRouter();
  const pathname = usePathname();

  const [period, setPeriod] = React.useState<"1d" | "7d" | "30d">(
    initialPeriod as "1d" | "7d" | "30d",
  );
  const [provinceFilter, setProvinceFilter] = React.useState("all");
  const [refreshing, setRefreshing] = React.useState(false);
  const [autoRefreshInterval, setAutoRefreshInterval] = React.useState<
    "off" | "5s" | "10s" | "30s"
  >("off");
  const [isFullscreen, setIsFullscreen] = React.useState(false);

  const [stats, setStats] = React.useState<AuditStats | null>(initialStats);
  const [regionStats, setRegionStats] = React.useState<AuditRegionStat[]>(initialRegionStats);
  const [operations, setOperations] = React.useState<OperationLog[]>(initialOperations);
  const [runtimeLogs, setRuntimeLogs] = React.useState<RuntimeLog[]>(initialRuntimeLogs);

  // Client-side polling for data refresh (no server component re-render, no trace logs)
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
        timer = setInterval(async () => {
          if (refreshing) return;
          setRefreshing(true);
          try {
            const [newStats, newRegionStats, newOperations, newRuntimeLogs] = await Promise.all([
              pollingApi.fetchAuditStats(),
              pollingApi.fetchAuditRegionStats(
                period === "1d" ? 1 : period === "7d" ? 7 : 30,
              ),
              pollingApi.fetchOperationLogs({ page: 1, size: 100 }),
              pollingApi.fetchRuntimeLogs({ page: 1, size: 100 }),
            ]);
            if (newStats) setStats(newStats);
            if (newRegionStats) setRegionStats(newRegionStats.stats ?? []);
            if (newOperations) setOperations(newOperations.records ?? []);
            if (newRuntimeLogs) setRuntimeLogs(newRuntimeLogs.records ?? []);
          } catch {
            // Silently ignore polling errors
          } finally {
            setRefreshing(false);
          }
        }, ms);
      }
    };
    start();
    return () => {
      if (timer) clearInterval(timer);
    };
  }, [autoRefreshInterval, refreshing, period, pollingApi]);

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

  const handleRefresh = async () => {
    setRefreshing(true);
    try {
      const [newStats, newRegionStats, newOperations, newRuntimeLogs] = await Promise.all([
        pollingApi.fetchAuditStats(),
        pollingApi.fetchAuditRegionStats(
          period === "1d" ? 1 : period === "7d" ? 7 : 30,
        ),
        pollingApi.fetchOperationLogs({ page: 1, size: 100 }),
        pollingApi.fetchRuntimeLogs({ page: 1, size: 100 }),
      ]);
      if (newStats) setStats(newStats);
      if (newRegionStats) setRegionStats(newRegionStats.stats ?? []);
      if (newOperations) setOperations(newOperations.records ?? []);
      if (newRuntimeLogs) setRuntimeLogs(newRuntimeLogs.records ?? []);
      toast.success("遥测数据已刷新");
    } catch {
      toast.error("刷新失败");
    } finally {
      setRefreshing(false);
    }
  };

  const updatePeriod = (next: "1d" | "7d" | "30d") => {
    setPeriod(next);
    startTransition(() => {
      router.replace(`${pathname}?period=${next}`, { scroll: false });
    });
  };

  const onIntervalChange = (next: "off" | "5s" | "10s" | "30s") => {
    setAutoRefreshInterval(next);
  };

  const stream = React.useMemo(
    () => mergeStream(operations, runtimeLogs),
    [operations, runtimeLogs],
  );

  const regionTotals = React.useMemo(
    () => ({
      operationCount: regionStats.reduce(
        (s, r) => s + r.operationCount,
        0,
      ),
      uniqueIpCount: regionStats.reduce(
        (s, r) => s + r.uniqueIpCount,
        0,
      ),
      errorCount: regionStats.reduce((s, r) => s + r.errorCount, 0),
      provinces: new Set(regionStats.map((r) => r.province)).size,
      cities: new Set(
        regionStats.map((r) => `${r.province}|${r.city ?? ""}`),
      ).size,
    }),
    [regionStats],
  );

  const topProvinces = React.useMemo(() => {
    const totals = new Map<string, number>();
    regionStats.forEach((row) => {
      totals.set(
        row.province,
        (totals.get(row.province) ?? 0) + row.operationCount,
      );
    });
    return [...totals.entries()]
      .map(([province, operationCount]) => ({ province, operationCount }))
      .sort((a, b) => b.operationCount - a.operationCount)
      .slice(0, 6);
  }, [regionStats]);
  const maxProvinceCount = topProvinces[0]?.operationCount ?? 0;

  const filteredRegions =
    provinceFilter === "all"
      ? regionStats
      : regionStats.filter((s) => s.province === provinceFilter);

  /* 24h 流量波形 */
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
        counts[23 - diffHour] += 1;
      }
    }
    return { counts, anchorHour };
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
      (stats?.auditSuccessCount ?? 0) +
      (stats?.auditFailCount ?? 0);
    if (total === 0) return null;
    return Math.round(((stats?.auditSuccessCount ?? 0) / total) * 100);
  }, [stats]);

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

  const kpis = buildKpis(stats, regionTotals);

  const levelStats = React.useMemo(() => {
    const map = new Map<string, number>();
    runtimeLogs.forEach((r) => {
      map.set(r.level, (map.get(r.level) ?? 0) + 1);
    });
    return map;
  }, [runtimeLogs]);

  return (
    <div
      ref={fullscreenRef}
      className="tel-scope grid min-h-0 gap-4 overflow-hidden p-4 text-tel-text"
      style={{
        gridTemplateRows: "auto auto 1fr auto",
        // 布局链上层只有 min-height（无确定高度），h-full 会退化为 auto 导致整体滚动。
        // 这里直接用视口高度减去 top/bottom 布局高度与 SidebarNav 的 p-4（2rem）得到确定高度。
        height: isFullscreen
          ? "100dvh"
          : "calc(100dvh - var(--dp-layout-top-h, 0px) - var(--dp-layout-bottom-h, 0px) - 2rem)",
      }}
    >
      {/* 控制台顶栏 */}
      <ConsoleTopBar
        period={period}
        onPeriodChange={updatePeriod}
        refreshing={refreshing}
        onRefresh={handleRefresh}
        autoRefreshInterval={autoRefreshInterval}
        onIntervalChange={onIntervalChange}
        isFullscreen={isFullscreen}
        onToggleFullscreen={toggleFullscreen}
      />

      {/* KPI 遥测带 */}
      <KpiStrip kpis={kpis} />

      {/* 主内容区域 */}
      <div
        className="grid min-h-0 gap-3"
        style={{ gridTemplateRows: "1fr auto" }}
      >
        <div
          className="grid min-h-0 grid-cols-1 gap-3 xl:grid-cols-12"
          style={{ gridTemplateRows: "1fr" }}
        >
          {/* 左侧：地域分布（占 8 列） */}
          <div className="grid min-h-0 xl:col-span-8">
            <GeoChart
              topProvinces={topProvinces}
              regionTotals={regionTotals}
              maxProvinceCount={maxProvinceCount}
              filteredRegions={filteredRegions}
              provinceFilter={provinceFilter}
              setProvinceFilter={setProvinceFilter}
            />
          </div>

          {/* 右侧：登录健康 + 运行健康 + 实时事件流 */}
          <div
            className="grid min-h-0 gap-3 xl:col-span-4"
            style={{ gridTemplateRows: "auto auto 1fr" }}
          >
            <LoginHealth
              percentage={auditSuccessRate}
              provinces={regionTotals.provinces}
              cities={regionTotals.cities}
              avgCostMs={avgCostMs}
              errorCount={regionTotals.errorCount}
            />
            <RuntimeHealth
              runtimeTotal={runtimeLogs.length}
              levelStats={levelStats}
              runtimeLogs={runtimeLogs}
            />
            <StreamTerminal stream={stream} />
          </div>
        </div>

        {/* 底遥测行 */}
        <div className="grid grid-cols-1 gap-3 lg:grid-cols-12">
          <div className="grid lg:col-span-6">
            <HourlyRow
              counts={hourly.counts}
              anchorHour={hourly.anchorHour}
              max={maxHourly}
            />
          </div>
          <div className="grid lg:col-span-2">
            <ThroughputRow
              operations={operations}
              rps={rps}
              counts={hourly.counts}
              anchorHour={hourly.anchorHour}
            />
          </div>
          <div className="grid lg:col-span-4">
            <TopModulesRow
              topModules={topModules}
              maxModuleCount={maxModuleCount}
            />
          </div>
        </div>
      </div>
    </div>
  );
}
