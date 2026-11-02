import { OverviewClient } from "./components/overview-client";
import {
  fetchAuditRegionStats,
  fetchAuditStats,
  fetchOperationLogs,
  fetchRuntimeLogs,
} from "@/lib/audit-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";

interface OverviewSearchParams {
  period?: string;
  page?: string;
  size?: string;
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
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const period = normalizePeriod(params.period);

  const [stats, regionStats, operations, runtimeLogs] = await Promise.all([
    fetchAuditStats().catch(() => null),
    fetchAuditRegionStats(daysOfPeriod(period)).catch(() => null),
    fetchOperationLogs({ page, size }).catch(() => null),
    fetchRuntimeLogs({ page, size }).catch(() => null),
  ]);

  return (
    <OverviewClient
      initialStats={stats}
      initialRegionStats={regionStats?.stats ?? []}
      initialOperations={operations}
      initialRuntimeLogs={runtimeLogs}
      initialPage={page}
      initialSize={size}
      initialPeriod={period}
    />
  );
}
