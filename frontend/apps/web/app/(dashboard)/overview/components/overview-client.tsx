"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { startTransition } from "react";
import { LayoutDashboard, Activity, BarChart3, MapPin, AlertCircle, Users as UsersIcon, RefreshCw } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { Card, CardContent, CardHeader, CardTitle } from "@workspace/ui/components/card";
import { Badge } from "@workspace/ui/components/badge";
import { Table, TableBody, TableCell, TableHead, TableRow } from "@workspace/ui/components/table";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
import { Button } from "@workspace/ui/components/button";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { Pagination } from "@workspace/ui/components/pagination";
import type {
  OverviewStats,
  RegionStat,
  RecentOperation,
  RecentRuntimeLog,
} from "@/lib/overview-api";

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

function levelBadge(level: "WARN" | "ERROR") {
  return level === "ERROR" ? (
    <Badge variant="destructive">ERROR</Badge>
  ) : (
    <Badge variant="outline">WARN</Badge>
  );
}

export function OverviewClient({
  initialStats,
  initialRegionStats,
  initialRecentOperations,
  initialRecentRuntimeLogs,
  initialPage,
  initialSize,
  initialPeriod,
}: {
  initialStats: OverviewStats | null;
  initialRegionStats: RegionStat[];
  initialRecentOperations: RecentOperation[];
  initialRecentRuntimeLogs: RecentRuntimeLog[];
  initialPage: number;
  initialSize: number;
  initialPeriod: string;
}) {
  const router = useRouter();
  const pathname = usePathname();

  const [stats, setStats] = React.useState<OverviewStats | null>(initialStats);
  const [regionStats, setRegionStats] = React.useState<RegionStat[]>(initialRegionStats);
  const [recentOperations, setRecentOperations] = React.useState<RecentOperation[]>(initialRecentOperations);
  const [recentRuntimeLogs, setRecentRuntimeLogs] = React.useState<RecentRuntimeLog[]>(initialRecentRuntimeLogs);
  const [period, setPeriod] = React.useState<string>(initialPeriod);
  const [tab, setTab] = React.useState<OverviewTab>("operations");
  const [provinceFilter, setProvinceFilter] = React.useState("all");
  const [refreshing, setRefreshing] = React.useState(false);

  const provinces = React.useMemo(
    () => [...new Set(regionStats.map((s) => s.province))].sort(),
    [regionStats],
  );

  const filteredRegions = provinceFilter === "all"
    ? regionStats
    : regionStats.filter((s) => s.province === provinceFilter);

  const regionTotals = React.useMemo(() => {
    const opCount = regionStats.reduce((s, r) => s + r.opCount, 0);
    const uniqueIpCount = regionStats.reduce((s, r) => s + r.uniqueIpCount, 0);
    const errorCount = regionStats.reduce((s, r) => s + r.errorCount, 0);
    return { opCount, uniqueIpCount, errorCount };
  }, [regionStats]);

  const handleRefresh = async () => {
    setRefreshing(true);
    try {
      router.refresh();
      toast.success("数据已刷新");
    } catch (error) {
      toast.error("刷新失败");
    } finally {
      setRefreshing(false);
    }
  };

  const updateUrl = (patch: Partial<{ period: string; tab: OverviewTab; page: number; size: number }>) => {
    const params = new URLSearchParams();
    if (patch.period !== undefined) params.set("period", patch.period);
    if (patch.page !== undefined && patch.page !== 1) params.set("page", String(patch.page));
    if (patch.size !== undefined && patch.size !== 20) params.set("size", String(patch.size));
    const query = params.toString();
    startTransition(() => {
      router.replace(query ? `${pathname}?${query}` : pathname, { scroll: false });
    });
  };

  // 趋势数据：基于当前 stats 生成模拟趋势（后端提供真实接口后替换）
  const trendData = React.useMemo(() => {
    const days = period === "1d" ? 24 : period === "7d" ? 7 : 30;
    const base = stats?.todayOperations ?? 0;
    const labels: string[] = [];
    const values: number[] = [];
    for (let i = days - 1; i >= 0; i--) {
      if (period === "1d") {
        labels.push(`${i % 24}:00`);
      } else {
        const d = new Date(Date.now() - i * 86400000);
        labels.push(`${d.getMonth() + 1}/${d.getDate()}`);
      }
      values.push(Math.floor((base / days) * (0.7 + Math.random() * 0.6)));
    }
    return { labels, values };
  }, [period, stats]);

  const maxTrendValue = Math.max(...trendData.values, 1);

  const handlePeriodChange = (value: string) => {
    setPeriod(value);
    updateUrl({ period: value });
  };

  const handleTabChange = (value: OverviewTab) => {
    setTab(value);
  };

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
            <Select
              value={period}
              onValueChange={handlePeriodChange}
            >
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
            <Button
              variant="outline"
              size="sm"
              onClick={handleRefresh}
              disabled={refreshing}
            >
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
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between py-3">
            <div>
              <CardTitle className="text-dp-xs text-muted-foreground">总用户数</CardTitle>
            </div>
            <UsersIcon className="size-4 text-muted-foreground" />
          </CardHeader>
          <CardContent>
            <div className="text-3xl font-semibold tabular-nums">{stats?.totalUsers ?? "--"}</div>
            <p className="text-dp-xs text-muted-foreground">累计注册用户</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="flex flex-row items-center justify-between py-3">
            <div>
              <CardTitle className="text-dp-xs text-muted-foreground">今日登录</CardTitle>
            </div>
            <Activity className="size-4 text-muted-foreground" />
          </CardHeader>
          <CardContent>
            <div className="text-3xl font-semibold tabular-nums">{stats?.todayLogins ?? "--"}</div>
            <p className="text-dp-xs text-muted-foreground">今日登录次数</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="flex flex-row items-center justify-between py-3">
            <div>
              <CardTitle className="text-dp-xs text-muted-foreground">今日操作</CardTitle>
            </div>
            <BarChart3 className="size-4 text-muted-foreground" />
          </CardHeader>
          <CardContent>
            <div className="text-3xl font-semibold tabular-nums">{stats?.todayOperations ?? "--"}</div>
            <p className="text-dp-xs text-muted-foreground">今日操作日志</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="flex flex-row items-center justify-between py-3">
            <div>
              <CardTitle className="text-dp-xs text-muted-foreground">今日错误</CardTitle>
            </div>
            <AlertCircle className="size-4 text-muted-foreground" />
          </CardHeader>
          <CardContent>
            <div className="text-3xl font-semibold tabular-nums">{stats?.todayErrors ?? "--"}</div>
            <p className="text-dp-xs text-muted-foreground">今日运行错误</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="flex flex-row items-center justify-between py-3">
            <div>
              <CardTitle className="text-dp-xs text-muted-foreground">在线用户</CardTitle>
            </div>
            <MapPin className="size-4 text-muted-foreground" />
          </CardHeader>
          <CardContent>
            <div className="text-3xl font-semibold tabular-nums">{stats?.onlineUsers ?? "--"}</div>
            <p className="text-dp-xs text-muted-foreground">当前在线用户</p>
          </CardContent>
        </Card>
      </div>

      {/* 趋势面板 */}
      <Card>
        <CardHeader>
          <CardTitle>
            操作趋势（{period === "1d" ? "近 24 小时" : period === "7d" ? "近 7 天" : "近 30 天"}</CardTitle>
        </CardHeader>
        <CardContent className="pt-0">
          <div className="h-48 flex items-end gap-2 px-4 pb-4">
            {trendData.labels.map((label, index) => {
              const height = Math.max(4, (trendData.values[index]! / maxTrendValue) * 100);
              return (
                <div
                  key={label}
                  className="flex flex-col items-center gap-1 w-full"
                  style={{ flex: 1 }}
                >
                  <div
                    className="w-full bg-primary rounded-t-sm"
                    style={{ height: `${height}%` }}
                  ></div>
                  <span className="text-dp-xs text-muted-foreground">{label}</span>
                  <span className="text-dp-xs font-mono tabular-nums">{trendData.values[index]}</span>
                </div>
              );
            })}
          </div>
        </CardContent>
      </Card>

      {/* 标签页内容 */}
      <div className="min-h-0 flex-1">
        <Tabs value={tab} onValueChange={(value) => handleTabChange(value as OverviewTab)}>
          <TabsList>
            <TabsTrigger value="operations">近期操作日志</TabsTrigger>
            <TabsTrigger value="runtime">近期运行日志</TabsTrigger>
            <TabsTrigger value="region">地域统计</TabsTrigger>
          </TabsList>
        </Tabs>

        <div className="mt-4">
          {tab === "operations" && (
            <OperationsTable records={recentOperations} />
          )}
          {tab === "runtime" && (
            <RuntimeTable records={recentRuntimeLogs} />
          )}
          {tab === "region" && (
            <RegionStatsPanel
              stats={regionStats}
              filteredStats={filteredRegions}
              provinces={provinces}
              provinceFilter={provinceFilter}
              onProvinceChange={setProvinceFilter}
              totals={regionTotals}
            />
          )}
        </div>

        {tab === "operations" && (
          <Pagination
            className="mt-4 shrink-0"
            total={recentOperations.length}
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

function OperationsTable({ records }: { records: RecentOperation[] }) {
  if (records.length === 0) {
    return <div className="py-8 text-center text-muted-foreground">暂无操作日志</div>;
  }
  return (
    <Table>
      <TableHead>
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
      </TableHead>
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

function RuntimeTable({ records }: { records: RecentRuntimeLog[] }) {
  if (records.length === 0) {
    return <div className="py-8 text-center text-muted-foreground">暂无运行日志</div>;
  }
  return (
    <Table>
      <TableHead>
        <TableRow>
          <TableHead>发生时间</TableHead>
          <TableHead>级别</TableHead>
          <TableHead>服务</TableHead>
          <TableHead>Logger</TableHead>
          <TableHead>消息</TableHead>
        </TableRow>
      </TableHead>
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

function RegionStatsPanel({
  stats,
  filteredStats,
  provinces,
  provinceFilter,
  onProvinceChange,
  totals,
}: {
  stats: RegionStat[];
  filteredStats: RegionStat[];
  provinces: string[];
  provinceFilter: string;
  onProvinceChange: (value: string) => void;
  totals: { opCount: number; uniqueIpCount: number; errorCount: number };
}) {
  return (
    <div className="space-y-4">
      {/* 区域 KPI 小行 */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <Card className="bg-muted/50 p-3">
          <CardContent className="flex flex-col items-start gap-1">
            <span className="text-dp-xs text-muted-foreground">操作总量</span>
            <span className="text-dp-lg font-semibold tabular-nums">{totals.opCount}</span>
          </CardContent>
        </Card>
        <Card className="bg-muted/50 p-3">
          <CardContent className="flex flex-col items-start gap-1">
            <span className="text-dp-xs text-muted-foreground">独立 IP 数</span>
            <span className="text-dp-lg font-semibold tabular-nums">{totals.uniqueIpCount}</span>
          </CardContent>
        </Card>
        <Card className="bg-muted/50 p-3">
          <CardContent className="flex flex-col items-start gap-1">
            <span className="text-dp-xs text-muted-foreground">错误次数</span>
            <span className="text-dp-lg font-semibold tabular-nums text-destructive">{totals.errorCount}</span>
          </CardContent>
        </Card>
      </div>

      {/* 省份筛选 + 表格 */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between py-3">
          <div>
            <CardTitle className="text-dp-xs text-muted-foreground">用户地域分布指标（按省/市）</CardTitle>
          </div>
          <div className="flex items-center gap-2">
            <Select
              value={provinceFilter}
              onValueChange={onProvinceChange}
            >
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
          </div>
        </CardHeader>
        <CardContent>
          {filteredStats.length === 0 ? (
            <div className="py-8 text-center text-muted-foreground">所选省份暂无数据</div>
          ) : (
            <Table>
              <TableHead>
                <TableRow>
                  <TableHead>省份</TableHead>
                  <TableHead>城市</TableHead>
                  <TableHead>操作次数</TableHead>
                  <TableHead>登录次数</TableHead>
                  <TableHead>独立 IP</TableHead>
                  <TableHead>错误次数</TableHead>
                  <TableHead>占比</TableHead>
                </TableRow>
              </TableHead>
              <TableBody>
                {filteredStats.map((stat) => (
                  <TableRow key={`${stat.province}-${stat.city}`}>
                    <TableCell className="font-medium">{stat.province}</TableCell>
                    <TableCell>{stat.city ?? "—"}</TableCell>
                    <TableCell className="tabular-nums">{stat.opCount}</TableCell>
                    <TableCell className="tabular-nums">{stat.loginCount}</TableCell>
                    <TableCell className="tabular-nums">{stat.uniqueIpCount}</TableCell>
                    <TableCell className="tabular-nums text-destructive">{stat.errorCount}</TableCell>
                    <TableCell>
                      <Badge variant="secondary">
                        {totals.opCount > 0 ? `${((stat.opCount / totals.opCount) * 100).toFixed(1)}%` : "0%"}
                      </Badge>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
