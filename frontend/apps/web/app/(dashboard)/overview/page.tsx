import { OverviewClient } from "./components/overview-client";
import { fetchOverviewStats, fetchRecentOperations, fetchRecentRuntimeLogs, fetchRegionStats } from "@/lib/overview-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";

interface OverviewSearchParams {
  period?: string;
  page?: string;
  size?: string;
}

function normalizePeriod(period?: string): string {
  return ["7d", "1d", "30d"].includes(period ?? "") ? (period as string) : "7d";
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

  const [stats, regionStats, recentOperations, recentRuntimeLogs] = await Promise.all([
    fetchOverviewStats().catch(() => null),
    fetchRegionStats().catch(() => []),
    fetchRecentOperations(size).catch(() => []),
    fetchRecentRuntimeLogs(size).catch(() => []),
  ]);

  return (
    <OverviewClient
      initialStats={stats}
      initialRegionStats={regionStats}
      initialRecentOperations={recentOperations}
      initialRecentRuntimeLogs={recentRuntimeLogs}
      initialPage={page}
      initialSize={size}
      initialPeriod={period}
    />
  );
}
