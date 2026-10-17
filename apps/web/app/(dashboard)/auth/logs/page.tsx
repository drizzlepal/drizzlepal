import { fetchAuditStats, fetchLoginLogs, fetchOperationLogs, fetchRuntimeLogs } from "@/lib/audit-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { LogsClient } from "./components/logs-client";

export const LOGS_TABS = ["operations", "logins", "runtime"] as const;
export type LogsTab = (typeof LOGS_TABS)[number];

interface LogsSearchParams {
  tab?: string;
  page?: string;
  size?: string;
  keyword?: string;
  result?: string;
  eventType?: string;
  level?: string;
}

function normalizeTab(tab?: string): LogsTab {
  return (LOGS_TABS as readonly string[]).includes(tab ?? "") ? (tab as LogsTab) : "operations";
}

export default async function LogsPage({
  searchParams,
}: {
  searchParams: Promise<LogsSearchParams>;
}) {
  const params = await searchParams;
  const tab = normalizeTab(params.tab);
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const keyword = params.keyword ?? "";
  const result =
    params.result === "SUCCESS" || params.result === "FAIL" ? params.result : undefined;
  const eventType =
    params.eventType && params.eventType !== "" ? params.eventType : undefined;
  const level = params.level === "WARN" || params.level === "ERROR" ? params.level : undefined;

  const [stats, operations, logins, runtime] = await Promise.all([
    fetchAuditStats().catch(() => null),
    tab === "operations"
      ? fetchOperationLogs({
          page,
          size,
          keyword: keyword || undefined,
          result: result as "SUCCESS" | "FAIL" | undefined,
        }).catch(() => null)
      : null,
    tab === "logins"
      ? fetchLoginLogs({
          page,
          size,
          eventType,
          keyword: keyword || undefined,
        }).catch(() => null)
      : null,
    tab === "runtime"
      ? fetchRuntimeLogs({
          page,
          size,
          level,
          messageKeyword: tab === "runtime" && keyword ? keyword : undefined,
        }).catch(() => null)
      : null,
  ]);

  return (
    <LogsClient
      stats={stats}
      tab={tab}
      initialPage={page}
      initialSize={size}
      initialKeyword={keyword}
      initialResult={result}
      initialEventType={eventType}
      initialLevel={level}
      initialOperations={operations}
      initialLogins={logins}
      initialRuntime={runtime}
    />
  );
}
