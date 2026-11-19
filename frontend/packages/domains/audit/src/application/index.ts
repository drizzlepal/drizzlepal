// Audit application layer - query DTOs that bound the audit domain to HTTP
// contracts. No transport calls here; the infrastructure layer turns these
// into requests.

import type { AuditOperationResult, RuntimeLog } from "../domain";

export interface DateRangeQuery {
  /** yyyy-MM-dd HH:mm:ss，含。 */
  timeFrom?: string;
  /** yyyy-MM-dd HH:mm:ss，含。 */
  timeTo?: string;
}

export interface OperationLogQuery extends DateRangeQuery {
  page?: number;
  size?: number;
  userId?: string;
  module?: string;
  action?: string;
  result?: AuditOperationResult;
  traceId?: string;
  /** 路径/操作人/模块/动作模糊匹配。 */
  keyword?: string;
  /** 省份过滤。 */
  province?: string;
  /** 城市过滤。 */
  city?: string;
  // detail 查询使用
  operationId?: string;
}

export interface OperationLogPageResponse {
  records: import("../domain").OperationLog[];
  total: number;
  page: number;
  size: number;
}

export interface AuthAuditLogQuery extends DateRangeQuery {
  page?: number;
  size?: number;
  eventType?: string;
  identifier?: string;
  terminal?: string;
  traceId?: string;
  /** 标识/用户名/失败原因模糊匹配。 */
  keyword?: string;
  /** 省份过滤。 */
  province?: string;
  /** 城市过滤。 */
  city?: string;
}

export interface AuthAuditLogPageResponse {
  records: import("../domain").AuthAuditLog[];
  total: number;
  page: number;
  size: number;
}

export interface RuntimeLogQuery extends DateRangeQuery {
  page?: number;
  size?: number;
  level?: RuntimeLog["level"];
  service?: string;
  traceId?: string;
  loggerKeyword?: string;
  /** 消息/异常关键字模糊匹配。 */
  messageKeyword?: string;
}

export interface RuntimeLogPageResponse {
  records: RuntimeLog[];
  total: number;
  page: number;
  size: number;
}

/** 地域统计响应（近 N 天，按操作次数倒序）。 */
export interface AuditRegionStatsResponse {
  stats: import("../domain").AuditRegionStat[];
}

/** 地域 IP 统计响应（指定省份/城市下的 IP 列表）。 */
export interface RegionIpStatsResponse {
  records: RegionIpStat[];
  total: number;
  page: number;
  size: number;
}

export interface RegionIpStat {
  ip: string;
  province: string;
  city: string;
  operationCount: number;
  auditCount: number;
  errorCount: number;
  lastOccurredAt: string | null;
}
