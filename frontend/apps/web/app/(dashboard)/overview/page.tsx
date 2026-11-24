import { OverviewClient } from "./components/overview-client";
import {
  fetchAuditRegionStats,
  fetchAuditStats,
  fetchOperationLogs,
  fetchRuntimeLogs,
} from "@/lib/audit-api";
import { auditPollingApi } from "@workspace/domains-audit/infrastructure";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;

interface OverviewSearchParams {
  period?: string;
}

function normalizePeriod(period?: string): string {
  return ["7d", "1d", "30d"].includes(period ?? "") ? (period as string) : "7d";
}

/** period → 地域统计天数窗口（后端 1~90）。 */
function daysOfPeriod(period: string): number {
  return period === "1d" ? 1 : period === "7d" ? 7 : 30;
}

export default async function OverviewPage({
  searchParams,
}: {
  searchParams: Promise<OverviewSearchParams>;
}) {
  const params = await searchParams;
  const period = normalizePeriod(params.period);
  const days = daysOfPeriod(period);

  const [stats, regionStats, operations, runtimeLogs] = await Promise.all([
    fetchAuditStats().catch(() => null),
    fetchAuditRegionStats(days).catch(() => null),
    fetchOperationLogs({ page: 1, size: 100 }).catch(() => null),
    fetchRuntimeLogs({ page: 1, size: 100 }).catch(() => null),
  ]);

  return (
    <OverviewClient
      initialStats={stats}
      initialRegionStats={regionStats?.stats ?? []}
      initialOperations={operations?.records ?? []}
      initialRuntimeLogs={runtimeLogs?.records ?? []}
      initialPeriod={period}
      // Pass polling API for client-side refresh
      pollingApi={auditPollingApi}
    />
  );
}
