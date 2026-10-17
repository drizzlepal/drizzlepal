"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { Search, X, Zap, LogIn, LogOut, AlertTriangle } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { Badge } from "@workspace/ui/components/badge";
import { Button } from "@workspace/ui/components/button";
import { Card, CardContent } from "@workspace/ui/components/card";
import {
  Drawer,
  DrawerClose,
  DrawerContent,
  DrawerDescription,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";
import { Pagination } from "@workspace/ui/components/pagination";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import {
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
} from "@workspace/ui/components/tabs";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { Input } from "@workspace/ui/components/input";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  fetchAuditTrace,
  fetchOperationLogDetail,
} from "@/lib/audit-api";
import type {
  AuditStats,
  AuditTraceView,
  LoginLog,
  OperationLog,
  RuntimeLog,
} from "@workspace/domains-audit/domain";
import type {
  LoginLogPageResponse,
  OperationLogPageResponse,
  RuntimeLogPageResponse,
} from "@workspace/domains-audit/application";
import {
  AUDIT_OPERATION_RESULT_LABELS,
  AUDIT_TRACE_ORIGIN_LABELS,
  LOGIN_AUDIT_EVENT_TYPE_LABELS,
} from "@workspace/domains-audit/domain";
import { OperationsTable } from "./operations-table";
import { LoginsTable } from "./logins-table";
import { RuntimeTable } from "./runtime-table";

export type LogsTab = "operations" | "logins" | "runtime";

interface TabState {
  page: number;
  size: number;
  keyword: string;
  result?: string;
  eventType?: string;
  level?: string;
}

interface LogsClientProps {
  stats: AuditStats | null;
  tab: LogsTab;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
  initialResult?: string;
  initialEventType?: string;
  initialLevel?: string;
  initialOperations: OperationLogPageResponse | null;
  initialLogins: LoginLogPageResponse | null;
  initialRuntime: RuntimeLogPageResponse | null;
}

function occurredAtText(value: string) {
  return value.replace("T", " ").slice(0, 19);
}

export function LogsClient(props: LogsClientProps) {
  const {
    stats,
    tab: initialTabFromUrl,
    initialPage,
    initialSize,
    initialKeyword,
    initialResult,
    initialEventType,
    initialLevel,
    initialOperations,
    initialLogins,
    initialRuntime,
  } = props;

  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();

  const initialStates: Record<LogsTab, TabState> = {
    operations: {
      page: initialPage,
      size: initialSize,
      keyword: initialKeyword,
      result: initialResult,
    },
    logins: {
      page: initialPage,
      size: initialSize,
      keyword: initialKeyword,
      eventType: initialEventType,
    },
    runtime: {
      page: initialPage,
      size: initialSize,
      keyword: initialKeyword,
      level: initialLevel,
    },
  };

  const [tabStates, setTabStates] = React.useState<Record<LogsTab, TabState>>(
    initialStates,
  );
  const [tab, setTab] = React.useState<LogsTab>(initialTabFromUrl);

  const currentState = tabStates[tab];
  const [keywordInput, setKeywordInput] = React.useState(currentState.keyword);
  const [traceOpen, setTraceOpen] = React.useState(false);
  const [traceQuery, setTraceQuery] = React.useState(initialKeyword);
  const [traceLoading, setTraceLoading] = React.useState(false);
  const [trace, setTrace] = React.useState<AuditTraceView | null>(null);
  const [detail, setDetail] = React.useState<
    | { kind: "operation"; record: OperationLog }
    | { kind: "login"; record: LoginLog }
    | { kind: "runtime"; record: RuntimeLog }
    | null
  >(null);
  const [detailOpen, setDetailOpen] = React.useState(false);

  // Tab 切换时同步关键词输入框
  React.useEffect(() => {
    setKeywordInput(currentState.keyword);
  }, [tab, currentState.keyword]);

  const updateParams = React.useCallback(
    (patch: Partial<TabState> & { tab?: LogsTab }) => {
      const nextTab = patch.tab ?? tab;
      const nextState = { ...tabStates[nextTab], ...patch };
      delete nextState.tab;

      setTabStates((prev) => ({ ...prev, [nextTab]: nextState }));
      if (nextTab !== tab) {
        setTab(nextTab);
      }

      const params = new URLSearchParams();
      const entries: Record<string, string | number | null> = {
        tab: nextTab,
        keyword: nextState.keyword || null,
        page: nextState.page === 1 ? null : nextState.page,
        size: nextState.size === 20 ? null : nextState.size,
        ...(nextState.result ? { result: nextState.result } : {}),
        ...(nextState.eventType ? { eventType: nextState.eventType } : {}),
        ...(nextState.level ? { level: nextState.level } : {}),
      };
      Object.entries(entries).forEach(([key, value]) => {
        if (value === null || value === "" || value === undefined) return;
        if (key === "page" && Number(value) === 1) return;
        if (key === "size" && Number(value) === 20) return;
        params.set(key, String(value));
      });
      const query = params.toString();
      startTransition(() => {
        router.replace(query ? `${pathname}?${query}` : pathname, {
          scroll: false,
        });
      });
    },
    [tab, tabStates, pathname, router, startTransition],
  );

  // 关键词 400ms 防抖后同步到 URL
  React.useEffect(() => {
    const timer = window.setTimeout(() => {
      if (keywordInput !== currentState.keyword) {
        updateParams({ keyword: keywordInput, page: 1 });
      }
    }, 400);
    return () => window.clearTimeout(timer);
  }, [keywordInput, currentState.keyword, updateParams]);

  const openTrace = async (traceId: string) => {
    setTraceOpen(true);
    setTraceLoading(true);
    try {
      setTrace(await fetchAuditTrace(traceId));
    } catch (error) {
      toast.error(getErrorMessage(error));
      setTrace(null);
    } finally {
      setTraceLoading(false);
    }
  };

  const openOperationDetail = async (id: string) => {
    try {
      const record = await fetchOperationLogDetail(id);
      setDetail({ kind: "operation", record });
      setDetailOpen(true);
    } catch (error) {
      toast.error(getErrorMessage(error));
    }
  };

  const activeData =
    tab === "operations"
      ? initialOperations
      : tab === "logins"
        ? initialLogins
        : initialRuntime;

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <KpiCard
          title="今日操作日志"
          value={stats?.operationTotal}
          icon={<Zap className="size-4" />}
        />
        <KpiCard
          title="今日登录成功"
          value={stats?.loginSuccessCount}
          icon={<LogIn className="size-4" />}
        />
        <KpiCard
          title="今日登录失败"
          value={stats?.loginFailCount}
          icon={<LogOut className="size-4" />}
        />
        <KpiCard
          title="今日运行错误"
          value={stats?.runtimeErrorCount}
          icon={<AlertTriangle className="size-4" />}
        />
      </div>

      <AdminToolbar
        title="系统日志管理"
        description="操作日志、登录日志与运行日志的查询、链路追踪与统计"
        keyword={keywordInput}
        onKeywordChange={(value) => setKeywordInput(value)}
        onCreate={() => {}}
        createAccess={false}
        extra={<TraceSearchButton
          query={traceQuery}
          onQueryChange={setTraceQuery}
          onOpen={openTrace}
        />}
      />

      {/* 日志分类切换与下拉筛选：与表格解耦，位于分页之上 */}
      <div className="flex min-h-0 flex-1 flex-col gap-2">
        <Tabs
          value={tab}
          onValueChange={(value) => updateParams({ tab: value as LogsTab })}
          className="flex min-h-0 flex-1 flex-col"
        >
          <TabsList variant="line">
            <TabsTrigger value="operations">操作日志</TabsTrigger>
            <TabsTrigger value="logins">登录日志</TabsTrigger>
            <TabsTrigger value="runtime">运行日志</TabsTrigger>
          </TabsList>
        </Tabs>

        <div className="flex items-center gap-2">
          {tab === "operations" && (
            <>
              <Select
                value={currentState.result ?? "all"}
                onValueChange={(value) =>
                  updateParams({
                    result: value === "all" ? undefined : value,
                    page: 1,
                    tab,
                  })
                }
              >
                <SelectTrigger className="w-32">
                  <SelectValue placeholder="结果筛选" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">全部结果</SelectItem>
                  {Object.entries(AUDIT_OPERATION_RESULT_LABELS).map(
                    ([value, label]) => (
                      <SelectItem key={value} value={value}>
                        {label}
                      </SelectItem>
                    ),
                  )}
                </SelectContent>
              </Select>
              {currentState.result ? (
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() =>
                    updateParams({ result: undefined, page: 1, tab })
                  }
                >
                  清除筛选
                </Button>
              ) : null}
            </>
          )}
          {tab === "logins" && (
            <>
              <Select
                value={currentState.eventType ?? "all"}
                onValueChange={(value) =>
                  updateParams({
                    eventType: value === "all" ? undefined : value,
                    page: 1,
                    tab,
                  })
                }
              >
                <SelectTrigger className="w-44">
                  <SelectValue placeholder="事件类型" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">全部事件</SelectItem>
                  {Object.entries(LOGIN_AUDIT_EVENT_TYPE_LABELS).map(
                    ([value, label]) => (
                      <SelectItem key={value} value={value}>
                        {label}
                      </SelectItem>
                    ),
                  )}
                </SelectContent>
              </Select>
              {currentState.eventType ? (
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() =>
                    updateParams({ eventType: undefined, page: 1, tab })
                  }
                >
                  清除筛选
                </Button>
              ) : null}
            </>
          )}
          {tab === "runtime" && (
            <>
              <Select
                value={currentState.level ?? "all"}
                onValueChange={(value) =>
                  updateParams({
                    level: value === "all" ? undefined : value,
                    page: 1,
                    tab,
                  })
                }
              >
                <SelectTrigger className="w-32">
                  <SelectValue placeholder="级别筛选" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">全部级别</SelectItem>
                  <SelectItem value="WARN">WARN</SelectItem>
                  <SelectItem value="ERROR">ERROR</SelectItem>
                </SelectContent>
              </Select>
              {currentState.level ? (
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() =>
                    updateParams({ level: undefined, page: 1, tab })
                  }
                >
                  清除筛选
                </Button>
              ) : null}
            </>
          )}
        </div>

        <Pagination
          className="shrink-0"
          total={activeData?.total ?? 0}
          page={currentState.page}
          pageSize={currentState.size}
          onPageChange={(nextPage) =>
            updateParams({ page: nextPage, tab })
          }
          onPageSizeChange={(nextSize) =>
            updateParams({ size: nextSize, page: 1, tab })
          }
        />
      </div>

      <div className="min-h-0 flex-1">
        {tab === "operations" ? (
          <OperationsTable
            records={initialOperations?.records ?? []}
            loading={!initialOperations}
            onDetailClick={openOperationDetail}
            onTraceClick={openTrace}
          />
        ) : tab === "logins" ? (
          <LoginsTable
            records={initialLogins?.records ?? []}
            loading={!initialLogins}
            onDetailClick={(record) => {
              setDetail({ kind: "login", record });
              setDetailOpen(true);
            }}
            onTraceClick={openTrace}
          />
        ) : (
          <RuntimeTable
            records={initialRuntime?.records ?? []}
            loading={!initialRuntime}
            onDetailClick={(record) => {
              setDetail({ kind: "runtime", record });
              setDetailOpen(true);
            }}
            onTraceClick={openTrace}
          />
        )}
      </div>

      <TraceDrawer
        open={traceOpen}
        loading={traceLoading}
        trace={trace}
        onClose={() => setTraceOpen(false)}
      />
      <DetailViewer
        detail={detail}
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
      />
    </div>
  );
}

function KpiCard({
  title,
  value,
  icon,
}: {
  title: string;
  value?: number | null;
  icon: React.ReactNode;
}) {
  return (
    <Card>
      <CardContent className="flex items-center justify-between gap-2 py-4">
        <div className="space-y-1">
          <p className="text-dp-xs text-muted-foreground">{title}</p>
          <p className="text-2xl font-semibold tabular-nums">
            {value === null || value === undefined ? "--" : value}
          </p>
        </div>
        <div className="rounded-dp-md border border-border bg-muted/50 p-2 text-muted-foreground">
          {icon}
        </div>
      </CardContent>
    </Card>
  );
}

function TraceSearchButton({
  query,
  onQueryChange,
  onOpen,
}: {
  query: string;
  onQueryChange: (query: string) => void;
  onOpen: (traceId: string) => Promise<void>;
}) {
  const [submitting, setSubmitting] = React.useState(false);

  async function open() {
    const traceId = query.trim();
    if (!traceId) return;
    setSubmitting(true);
    try {
      await onOpen(traceId);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="flex items-center gap-2">
      <Input
        value={query}
        onChange={(event) => onQueryChange(event.target.value)}
        onKeyDown={(event) => {
          if (event.key === "Enter") void open();
        }}
        placeholder="traceId 链路查询"
        className="w-64"
      />
      <Button
        variant="secondary"
        disabled={submitting || !query.trim()}
        onClick={() => void open()}
      >
        链路视图
      </Button>
    </div>
  );
}

/** 链路视图抽屉：同一 traceId 下三类事件的时间线。 */
function TraceDrawer({
  open,
  loading,
  trace,
  onClose,
}: {
  open: boolean;
  loading: boolean;
  trace: AuditTraceView | null;
  onClose: () => void;
}) {
  return (
    <Drawer open={open} onOpenChange={(nextOpen) => !nextOpen && onClose()} direction="right">
      <DrawerContent className="w-full sm:max-w-xl">
        <DrawerHeader className="flex-row items-center justify-between gap-2 pb-2">
          <div className="space-y-1">
            <DrawerTitle>链路视图</DrawerTitle>
            <DrawerDescription>{trace?.traceId} · 近 24 小时</DrawerDescription>
          </div>
          <DrawerClose asChild>
            <Button variant="ghost" size="icon" aria-label="关闭">
              <X />
            </Button>
          </DrawerClose>
        </DrawerHeader>
        <div className="flex-1 space-y-2 overflow-y-auto px-5 pb-5">
          {loading && <p className="text-dp-sm text-muted-foreground">加载中…</p>}
          {!loading && trace?.entries.length === 0 && (
            <p className="text-dp-sm text-muted-foreground">近 24 小时内没有相关审计事件。</p>
          )}
          {trace?.entries.map((entry, index) => (
            <div key={`${entry.origin}-${entry.occurredAt}-${index}`} className="space-y-1">
              <div className="flex items-center gap-2">
                <Badge variant={entry.level === "ERROR" || entry.level === "FAIL" ? "destructive" : "secondary"}>
                  {AUDIT_TRACE_ORIGIN_LABELS[entry.origin]}
                </Badge>
                <span className="font-mono text-dp-xs text-muted-foreground">
                  {occurredAtText(entry.occurredAt)}
                </span>
              </div>
              <p className="text-dp-sm font-medium">{entry.detail}</p>
              <p className="font-mono text-dp-xs text-muted-foreground">{entry.summary}</p>
              <hr className="border-border/60" />
            </div>
          ))}
        </div>
      </DrawerContent>
    </Drawer>
  );
}

/** 详情抽屉：操作/认证/运行日志三类按需展示字段。 */
function DetailViewer({
  detail,
  open,
  onClose,
}: {
  detail:
    | { kind: "operation"; record: OperationLog }
    | { kind: "login"; record: LoginLog }
    | { kind: "runtime"; record: RuntimeLog }
    | null;
  open: boolean;
  onClose: () => void;
}) {
  if (!detail) return null;
  return (
    <Drawer open={open} onOpenChange={(nextOpen) => !nextOpen && onClose()} direction="right">
      <DrawerContent className="w-full sm:max-w-2xl">
        <DrawerHeader className="flex-row items-center justify-between gap-2 pb-2">
          <div className="space-y-1">
            <DrawerTitle>
              {detail.kind === "operation"
                ? "操作日志详情"
                : detail.kind === "login"
                  ? "登录日志详情"
                  : "运行日志详情"}
            </DrawerTitle>
            <DrawerDescription>
              {occurredAtText(detail.record.occurredAt)}
            </DrawerDescription>
          </div>
          <DrawerClose asChild>
            <Button variant="ghost" size="icon" aria-label="关闭">
              <X />
            </Button>
          </DrawerClose>
        </DrawerHeader>
        <div className="flex-1 overflow-y-auto px-5 pb-5">
          <DetailRows rows={detailRowEntries(detail)} />
          {detail.kind === "operation" && detail.record.paramsDigest ? (
            <pre className="mt-3 max-h-80 overflow-auto rounded-dp-md border border-border bg-muted/40 p-3 font-mono text-dp-xs whitespace-pre-wrap break-all">
              {detail.record.paramsDigest}
            </pre>
          ) : null}
          {detail.kind === "runtime" && detail.record.exception ? (
            <pre className="mt-3 max-h-96 overflow-auto rounded-dp-md border border-border bg-muted/40 p-3 font-mono text-dp-xs break-all">
              {detail.record.exception}
            </pre>
          ) : null}
        </div>
      </DrawerContent>
    </Drawer>
  );
}

/** 详情字段（键值对）标注。 */
function detailRowEntries(
  detail: { kind: "operation" | "login" | "runtime"; record: OperationLog | LoginLog | RuntimeLog },
): Array<[string, string]> {
  const record = detail.record as unknown as Record<string, unknown>;
  if (detail.kind === "operation") {
    return Object.entries(record)
      .filter(([key]) => key !== "paramsDigest")
      .map(([key, value]) => [
        key === "paramsDigest" ? "参数摘要" : FIELD_LABELS[key] ?? key,
        value == null || value === ""
          ? "--"
          : key === "result"
            ? AUDIT_OPERATION_RESULT_LABELS[value as "SUCCESS"] ?? String(value)
            : String(value),
      ]);
  }
  return Object.entries(record)
    .filter(([key]) => key !== "exception")
    .map(([key, value]) => [
      FIELD_LABELS[key] ?? key,
      value == null || value === ""
        ? "--"
        : key === "eventType"
          ? (EVENT_TYPE_LABELS[String(value)] ?? String(value))
          : String(value),
    ]);
}

const EVENT_TYPE_LABELS: Record<string, string> = LOGIN_AUDIT_EVENT_TYPE_LABELS;

const FIELD_LABELS: Record<string, string> = {
  id: "记录编码",
  traceId: "traceId",
  occurredAt: "发生时间",
  userId: "用户编码",
  username: "用户名",
  module: "模块",
  action: "动作",
  method: "采集方式",
  path: "请求路径",
  targetType: "对象类型",
  targetId: "对象编码",
  result: "结果",
  errorCode: "错误码",
  clientIp: "客户端 IP",
  userAgent: "User-Agent",
  costMs: "耗时",
  eventType: "事件类型",
  identifier: "登录标识",
  sessionId: "会话编码",
  terminal: "终端",
  deviceId: "设备编码",
  failReason: "失败原因",
  level: "级别",
  service: "服务",
  logger: "Logger",
  thread: "线程",
  message: "消息",
};

function DetailRows({ rows }: { rows: Array<[string, string]> }) {
  return (
    <div className="space-y-1">
      {rows.map((entry) => (
        <div key={String(entry[0])} className="flex gap-2 text-dp-sm py-0.5">
          <span className="w-32 shrink-0 text-muted-foreground">{entry[0]}</span>
          <span className="min-w-0 break-all">{entry[1]}</span>
        </div>
      ))}
    </div>
  );
}
