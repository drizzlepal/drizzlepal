import { fetchAuthAuditLogs, fetchOperationLogs, fetchRuntimeLogs } from "@/lib/client/apis/audit-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { LogsClient } from "./components/logs-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "审计日志管理" };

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

  const [operations, authAudits, runtime] = await Promise.all([
    tab === "operations"
      ? fetchOperationLogs({
          page,
          size,
          keyword: keyword || undefined,
          result: result as "SUCCESS" | "FAIL" | undefined,
        }).catch(() => null)
      : null,
    tab === "logins"
      ? fetchAuthAuditLogs({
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
      tab={tab}
      initialPage={page}
      initialSize={size}
      initialKeyword={keyword}
      initialResult={result}
      initialEventType={eventType}
      initialLevel={level}
      initialOperations={operations}
      initialAuthAudits={authAudits}
      initialRuntime={runtime}
    />
  );
}
