// Audit infrastructure - HTTP request definitions for the audit log admin
// endpoints. Transport-agnostic: the concrete transport is injected by the app
// shell. Backend: domains/audit controller/admin/*.`;

import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type {
  AuditStats,
  AuditTraceView,
  OperationLog,
} from "../domain";
import type {
  AuditRegionStatsResponse,
  AuthAuditLogPageResponse,
  AuthAuditLogQuery,
  OperationLogPageResponse,
  OperationLogQuery,
  RegionIpStatsResponse,
  RuntimeLogPageResponse,
  RuntimeLogQuery,
} from "../application";

/** 把查询对象压平为可序列化查询参数（丢弃非原始值/空值，补 page/size 默认）。 */
function toParams<T extends object>(query?: T) {
  const params: Record<string, string | number | undefined | null> = {};
  Object.entries(query ?? {}).forEach(([key, value]) => {
    if (typeof value === "string" || typeof value === "number") {
      params[key] = value;
    }
  });
  const pageQuery = query as { page?: number } | undefined;
  const sizeQuery = query as { size?: number } | undefined;
  params.page = pageQuery?.page ?? 1;
  params.size = sizeQuery?.size ?? 20;
  return params;
}

export function createAuditApi(request: ApiRequest) {
  return {
    // ============ 操作日志 ============

    /** 分页查询操作日志。 */
    fetchOperationLogs: (query?: Omit<OperationLogQuery, "operationId">) =>
      request<OperationLogPageResponse>(
        `/admin/logs/operations${toQueryString(toParams(query))}`,
      ),

    /** 查询单条操作日志（含参数脱敏摘要），供详情抽屉使用。 */
    fetchOperationLogDetail: (id: string) =>
      request<OperationLog>(`/admin/logs/operations/${id}`),

    // ============ 认证审计日志 ============

    /** 分页查询认证与授权审计事件（登录/登出/令牌刷新 + 权限授权）。 */
    fetchAuthAuditLogs: (query?: AuthAuditLogQuery) =>
      request<AuthAuditLogPageResponse>(
        `/admin/logs/logins${toQueryString(toParams(query))}`,
      ),

    // ============ 运行日志 ============

    /** 分页查询 WARN/ERROR 运行日志（服务端 traceId 可跨类型关联）。 */
    fetchRuntimeLogs: (query?: RuntimeLogQuery) =>
      request<RuntimeLogPageResponse>(
        `/admin/logs/runtime${toQueryString(toParams(query))}`,
      ),

    // ============ 链路与统计 ============

    /** 同一 traceId 下三类审计事件的时间线视图（近 24 小时）。 */
    fetchAuditTrace: (traceId: string) =>
      request<AuditTraceView>(`/admin/logs/trace${toQueryString({ traceId })}`),

    /** 当日概览统计（KPI 卡片数据源）。 */
    fetchAuditStats: () => request<AuditStats>("/admin/logs/stats"),

    /** 近 N 天地域维度统计（1~90，按操作次数倒序）。 */
    fetchAuditRegionStats: (days: number) =>
      request<AuditRegionStatsResponse>(
        `/admin/logs/stats/region${toQueryString({ days })}`,
      ),

    /** 获取指定省份/城市的 IP 列表（操作日志 + 审计日志合并去重，按出现频次倒序）。 */
    fetchRegionIpStats: (params: {
      province: string;
      city?: string;
      days?: number;
      keyword?: string;
      page?: number;
      size?: number;
    }) =>
      request<RegionIpStatsResponse>(
        `/admin/logs/stats/region/ips${toQueryString(toParams(params))}`,
      ),
  };
}

// Client-side fetch functions for polling (bypass server component re-render)
// These use native fetch to avoid trace logging on polling endpoints
export interface AuditPollingApi {
  fetchAuditStats: () => Promise<AuditStats | null>;
  fetchAuditRegionStats: (days: number) => Promise<AuditRegionStatsResponse | null>;
  fetchOperationLogs: (query?: Omit<OperationLogQuery, "operationId">) => Promise<OperationLogPageResponse | null>;
  fetchRuntimeLogs: (query?: RuntimeLogQuery) => Promise<RuntimeLogPageResponse | null>;
}

export const auditPollingApi: AuditPollingApi = {
  /** 客户端轮询：获取概览统计 */
  fetchAuditStats: async (): Promise<AuditStats | null> => {
    try {
      const res = await fetch("/api/admin/logs/stats", { credentials: "include" });
      if (!res.ok) return null;
      return res.json();
    } catch {
      return null;
    }
  },

  /** 客户端轮询：获取地域统计 */
  fetchAuditRegionStats: async (days: number): Promise<AuditRegionStatsResponse | null> => {
    try {
      const res = await fetch(`/api/admin/logs/stats/region?days=${days}`, { credentials: "include" });
      if (!res.ok) return null;
      return res.json();
    } catch {
      return null;
    }
  },

  /** 客户端轮询：获取操作日志 */
  fetchOperationLogs: async (query?: Omit<OperationLogQuery, "operationId">): Promise<OperationLogPageResponse | null> => {
    try {
      const params = new URLSearchParams();
      if (query) {
        Object.entries(query).forEach(([key, value]) => {
          if (typeof value === "string" || typeof value === "number") {
            params.set(key, String(value));
          }
        });
      }
      params.set("page", "1");
      params.set("size", "100");
      const res = await fetch(`/api/admin/logs/operations?${params.toString()}`, { credentials: "include" });
      if (!res.ok) return null;
      return res.json();
    } catch {
      return null;
    }
  },

  /** 客户端轮询：获取运行日志 */
  fetchRuntimeLogs: async (query?: RuntimeLogQuery): Promise<RuntimeLogPageResponse | null> => {
    try {
      const params = new URLSearchParams();
      if (query) {
        Object.entries(query).forEach(([key, value]) => {
          if (typeof value === "string" || typeof value === "number") {
            params.set(key, String(value));
          }
        });
      }
      params.set("page", "1");
      params.set("size", "100");
      const res = await fetch(`/api/admin/logs/runtime?${params.toString()}`, { credentials: "include" });
      if (!res.ok) return null;
      return res.json();
    } catch {
      return null;
    }
  },
};
