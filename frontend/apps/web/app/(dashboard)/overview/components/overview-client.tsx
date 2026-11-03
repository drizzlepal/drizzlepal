"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { startTransition } from "react";
import { Activity, AlertCircle, BarChart3, LogIn, LogOut, RefreshCw } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { Card, CardContent, CardHeader, CardTitle } from "@workspace/ui/components/card";
import { Badge } from "@workspace/ui/components/badge";
import { Table, TableHeader, TableBody, TableCell, TableHead, TableRow } from "@workspace/ui/components/table";
import { Tabs, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
import { Button } from "@workspace/ui/components/button";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { Pagination } from "@workspace/ui/components/pagination";
import type {
  AuditRegionStat,
  AuditStats,
  OperationLogPageResponse,
  RuntimeLogPageResponse,
} from "@workspace/domains-audit/infrastructure";

const PERIODS = ["1d", "7d", "30d"] as const;

type OverviewTab = "operations" | "runtime" | "region";

function occurredAtText(value: string) {
  return value.replace("T", " ").slice(0, 19);
}

function resultBadge(result: "SUCCESS" | "FAIL") {
  return result === "SUCCESS" ? (
    <Badge variant="secondary">成功</Badge>
  ) : (
    <Badge variant="destructive">失败</Badge>
  );
}

function levelBadge(level: string) {
  return level === "ERROR" ? (
    <Badge variant="destructive">ERROR</Badge>
  ) : (
    <Badge variant="outline">WARN</Badge>
  );
}

/** 按省聚合操作次数（省份 Top 条形图数据）。 */
function provinceTotals(regionStats: AuditRegionStat[]) {
  const totals = new Map<string, number>();
  regionStats.forEach((row) => {
    totals.set(row.province, (totals.get(row.province) ?? 0) + row.operationCount);
  });
  return [...totals.entries()]
    .map(([province, operationCount]) => ({ province, operationCount }))
    .sort((a, b) => b.operationCount - a.operationCount)
    .slice(0, 8);
}

export function OverviewClient({
  initialStats,
  initialRegionStats,
  initialOperations,
  initialRuntimeLogs,
  initialPage,
  initialSize,
  initialPeriod,
}: {
  initialStats: AuditStats | null;
  initialRegionStats: AuditRegionStat[];
  initialOperations: OperationLogPageResponse | null;
  initialRuntimeLogs: RuntimeLogPageResponse | null;
  initialPage: number;
  initialSize: number;
  initialPeriod: string;
}) {
  const router = useRouter();
  const pathname = usePathname();

  const [period, setPeriod] = React.useState<string>(initialPeriod);
  const [tab, setTab] = React.useState<OverviewTab>("operations");
  const [provinceFilter, setProvinceFilter] = React.useState("all");
  const [refreshing, setRefreshing] = React.useState(false);

  const operations = initialOperations?.records ?? [];
  const runtimeLogs = initialRuntimeLogs?.records ?? [];
  const operationTotal = initialOperations?.total ?? 0;

  const provinces = React.useMemo(
    () => [...new Set(initialRegionStats.map((s) => s.province))].sort(),
    [initialRegionStats],
  );

  const filteredRegions = provinceFilter === "all"
    ? initialRegionStats
    : initialRegionStats.filter((s) => s.province === provinceFilter);

  const regionTotals = React.useMemo(
    () => ({
      operationCount: initialRegionStats.reduce((s, r) => s + r.operationCount, 0),
      loginCount: initialRegionStats.reduce((s, r) => s + r.loginCount, 0),
      uniqueIpCount: initialRegionStats.reduce((s, r) => s + r.uniqueIpCount, 0),
      errorCount: initialRegionStats.reduce((s, r) => s + r.errorCount, 0),
    }),
    [initialRegionStats],
  );

  const topProvinces = React.useMemo(() => provinceTotals(initialRegionStats), [initialRegionStats]);
  const maxProvinceCount = topProvinces[0]?.operationCount ?? 0;

  const handleRefresh = async () => {
    setRefreshing(true);
    try {
      router.refresh();
      toast.success("数据已刷新");
    } catch {
      toast.error("刷新失败");
    } finally {
      setRefreshing(false);
    }
  };

  const updateUrl = (patch: Partial<{ period: string; page: number; size: number }>) => {
    const params = new URLSearchParams();
    if (patch.period !== undefined) params.set("period", patch.period);
    if (patch.page !== undefined && patch.page !== 1) params.set("page", String(patch.page));
    if (patch.size !== undefined && patch.size !== 20) params.set("size", String(patch.size));
    const query = params.toString();
    startTransition(() => {
      router.replace(query ? `${pathname}?${query}` : pathname, { scroll: false });
    });
  };

  const handlePeriodChange = (value: string) => {
    setPeriod(value);
    updateUrl({ period: value });
  };

  const kpiCards = [
    { title: "今日操作", value: initialStats?.operationTotal, hint: "今日操作日志总量", icon: BarChart3 },
    { title: "登录成功", value: initialStats?.loginSuccessCount, hint: "今日登录成功次数", icon: LogIn },
    {
      title: "登录失败",
      value: initialStats?.loginFailCount,
      hint: "今日登录失败次数（含锁定）",
      icon: LogOut,
      tone: "text-destructive",
    },
    {
      title: "运行错误",
      value: initialStats?.runtimeErrorCount,
      hint: "今日 ERROR 级运行日志",
      icon: AlertCircle,
      tone: "text-destructive",
    },
  ];

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <AdminToolbar
        title="站长大屏"
        description="系统核心运维指标概览、地域分布与近期日志"
        keyword=""
        onKeywordChange={() => {}}
        onCreate={() => {}}
        createAccess={false}
        extra={
          <div className="flex items-center gap-2">
            <Select value={period} onValueChange={handlePeriodChange}>
              <SelectTrigger className="w-32">
                <SelectValue placeholder="时间范围" />
              </SelectTrigger>
              <SelectContent>
                {PERIODS.map((p) => (
                  <SelectItem key={p} value={p}>
                    {p === "1d" ? "近 24 小时" : p === "7d" ? "近 7 天" : "近 30 天"}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            <Button variant="outline" size="sm" onClick={handleRefresh} disabled={refreshing}>
              {refreshing ? (
                <RefreshCw className="size-3.5 animate-spin" />
              ) : (
                <RefreshCw className="size-3.5" />
              )}
              {refreshing ? "刷新中…" : "刷新"}
            </Button>
          </div>
        }
      />

      {/* KPI 卡片行 */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {kpiCards.map((kpi) => (
          <Card key={kpi.title}>
            <CardHeader className="flex flex-row items-center justify-between py-3">
              <div>
                <CardTitle className="text-dp-xs text-muted-foreground">{kpi.title}</CardTitle>
              </div>
              <Activity className={`size-4 text-muted-foreground ${kpi.tone ?? ""}`} aria-hidden />
            </CardHeader>
            <CardContent>
              <div className="text-3xl font-semibold tabular-nums">{kpi.value ?? "--"}</div>
              <p className="text-dp-xs text-muted-foreground">{kpi.hint}</p>
            </CardContent>
          </Card>
        ))}
      </div>

      {/* 标签页内容 */}
      <div className="min-h-0 flex-1">
        <Tabs value={tab} onValueChange={(value) => setTab(value as OverviewTab)}>
          <TabsList>
            <TabsTrigger value="operations">近期操作日志</TabsTrigger>
            <TabsTrigger value="runtime">近期运行日志</TabsTrigger>
            <TabsTrigger value="region">地域统计</TabsTrigger>
          </TabsList>
        </Tabs>

        <div className="mt-4">
          {tab === "operations" && <OperationsTable records={operations} />}
          {tab === "runtime" && <RuntimeTable records={runtimeLogs} />}
          {tab === "region" && (
            <div className="space-y-4">
              <RegionKpiRow totals={regionTotals} />
              <RegionTopBars topProvinces={topProvinces} maxCount={maxProvinceCount} />
              <RegionTable
                stats={filteredRegions}
                provinces={provinces}
                provinceFilter={provinceFilter}
                onProvinceChange={setProvinceFilter}
                totalOperationCount={regionTotals.operationCount}
              />
            </div>
          )}
        </div>

        {tab === "operations" && (
          <Pagination
            className="mt-4 shrink-0"
            total={operationTotal}
            page={initialPage}
            pageSize={initialSize}
            onPageChange={(nextPage) => updateUrl({ page: nextPage })}
            onPageSizeChange={(nextSize) => updateUrl({ page: 1, size: nextSize })}
          />
        )}
      </div>
    </div>
  );
}

/* ---------- 子组件 ---------- */

function OperationsTable({
  records,
}: {
  records: NonNullable<OperationLogPageResponse>["records"];
}) {
  if (records.length === 0) {
    return <div className="py-8 text-center text-muted-foreground">暂无操作日志</div>;
  }
  return (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead>发生时间</TableHead>
          <TableHead>用户</TableHead>
          <TableHead>模块</TableHead>
          <TableHead>动作</TableHead>
          <TableHead>请求路径</TableHead>
          <TableHead>结果</TableHead>
          <TableHead>客户端 IP</TableHead>
          <TableHead>耗时</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {records.map((record) => (
          <TableRow key={record.id}>
            <TableCell className="font-mono text-dp-xs">{occurredAtText(record.occurredAt)}</TableCell>
            <TableCell>{record.username ?? "--"}</TableCell>
            <TableCell className="text-dp-xs">{record.module}</TableCell>
            <TableCell className="text-dp-xs">{record.action}</TableCell>
            <TableCell className="text-dp-xs truncate max-w-[20rem]">{record.path ?? "--"}</TableCell>
            <TableCell>{resultBadge(record.result)}</TableCell>
            <TableCell className="font-mono text-dp-xs">{record.clientIp ?? "--"}</TableCell>
            <TableCell className="text-dp-xs tabular-nums">{record.costMs ?? "--"} ms</TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}

function RuntimeTable({
  records,
}: {
  records: NonNullable<RuntimeLogPageResponse>["records"];
}) {
  if (records.length === 0) {
    return <div className="py-8 text-center text-muted-foreground">暂无运行日志</div>;
  }
  return (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead>发生时间</TableHead>
          <TableHead>级别</TableHead>
          <TableHead>服务</TableHead>
          <TableHead>Logger</TableHead>
          <TableHead>消息</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {records.map((record) => (
          <TableRow key={record.id}>
            <TableCell className="font-mono text-dp-xs">{occurredAtText(record.occurredAt)}</TableCell>
            <TableCell>{levelBadge(record.level)}</TableCell>
            <TableCell className="text-dp-xs">{record.service ?? "--"}</TableCell>
            <TableCell className="text-dp-xs truncate max-w-[24rem]">{record.logger ?? "--"}</TableCell>
            <TableCell className="text-dp-xs break-all">{record.message}</TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}

function RegionKpiRow({
  totals,
}: {
  totals: { operationCount: number; loginCount: number; uniqueIpCount: number; errorCount: number };
}) {
  const cards = [
    { label: "操作总量", value: totals.operationCount, tone: "" },
    { label: "登录次数", value: totals.loginCount, tone: "" },
    { label: "独立 IP 数", value: totals.uniqueIpCount, tone: "" },
    { label: "错误次数", value: totals.errorCount, tone: "text-destructive" },
  ];
  return (
    <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
      {cards.map((card) => (
        <Card key={card.label} className="bg-muted/50 p-3">
          <CardContent className="flex flex-col items-start gap-1">
            <span className="text-dp-xs text-muted-foreground">{card.label}</span>
            <span className={`text-dp-lg font-semibold tabular-nums ${card.tone}`}>{card.value}</span>
          </CardContent>
        </Card>
      ))}
    </div>
  );
}

function RegionTopBars({
  topProvinces,
  maxCount,
}: {
  topProvinces: { province: string; operationCount: number }[];
  maxCount: number;
}) {
  if (topProvinces.length === 0) {
    return null;
  }
  return (
    <Card>
      <CardHeader className="py-3">
        <CardTitle className="text-dp-xs text-muted-foreground">省份操作次数 Top 8</CardTitle>
      </CardHeader>
      <CardContent className="space-y-2">
        {topProvinces.map((item) => (
          <div key={item.province} className="flex items-center gap-2">
            <span className="w-24 shrink-0 truncate text-dp-xs">{item.province}</span>
            <div className="h-4 flex-1 rounded-sm bg-muted overflow-hidden">
              <div
                className="h-full rounded-sm bg-primary"
                style={{ width: `${Math.max(4, (item.operationCount / maxCount) * 100)}%` }}
              />
            </div>
            <span className="w-16 text-right text-dp-xs font-mono tabular-nums">{item.operationCount}</span>
          </div>
        ))}
      </CardContent>
    </Card>
  );
}

function RegionTable({
  stats,
  provinces,
  provinceFilter,
  onProvinceChange,
  totalOperationCount,
}: {
  stats: AuditRegionStat[];
  provinces: string[];
  provinceFilter: string;
  onProvinceChange: (value: string) => void;
  totalOperationCount: number;
}) {
  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between py-3">
        <div>
          <CardTitle className="text-dp-xs text-muted-foreground">用户地域分布指标（按省/市）</CardTitle>
        </div>
        <Select value={provinceFilter} onValueChange={onProvinceChange}>
          <SelectTrigger className="w-40">
            <SelectValue
              placeholder={provinceFilter === "all" ? "全部省份" : provinces.find((p) => p === provinceFilter)}
            />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="all">全部省份</SelectItem>
            {provinces.map((p) => (
              <SelectItem key={p} value={p}>
                {p}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      </CardHeader>
      <CardContent>
        {stats.length === 0 ? (
          <div className="py-8 text-center text-muted-foreground">所选省份暂无数据</div>
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>省份</TableHead>
                <TableHead>城市</TableHead>
                <TableHead>操作次数</TableHead>
                <TableHead>登录次数</TableHead>
                <TableHead>独立 IP</TableHead>
                <TableHead>错误次数</TableHead>
                <TableHead>占比</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {stats.map((stat) => (
                <TableRow key={`${stat.province}-${stat.city ?? ""}`}>
                  <TableCell className="font-medium">{stat.province}</TableCell>
                  <TableCell>{stat.city ?? "—"}</TableCell>
                  <TableCell className="tabular-nums">{stat.operationCount}</TableCell>
                  <TableCell className="tabular-nums">{stat.loginCount}</TableCell>
                  <TableCell className="tabular-nums">{stat.uniqueIpCount}</TableCell>
                  <TableCell className="tabular-nums text-destructive">{stat.errorCount}</TableCell>
                  <TableCell>
                    <Badge variant="secondary">
                      {totalOperationCount > 0
                        ? `${((stat.operationCount / totalOperationCount) * 100).toFixed(1)}%`
                        : "0%"}
                    </Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </CardContent>
    </Card>
  );
}
