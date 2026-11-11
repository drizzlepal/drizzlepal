// Audit domain entities, enums and constants - match backend domains/audit.
// Pure domain layer: no framework, no transport, no runtime dependencies.

/** 认证与授权审计事件类型（与后端 AuthAuditEventTypeDomainValueObj 常量口径一致）。 */
export type AuthAuditEventType =
  | "LOGIN_SUCCESS"
  | "LOGIN_FAIL"
  | "LOGIN_LOCKED"
  | "LOGOUT"
  | "LOGOUT_ALL"
  | "REFRESH_REJECT"
  | "PERMISSION_GRANTED"
  | "RESOURCE_ACCESS_GRANTED"
  | "DATA_SCOPE_RESOLVED"
  | "USER_SCOPE_CHECKED";

export const AUTH_AUDIT_EVENT_TYPES: AuthAuditEventType[] = [
  "LOGIN_SUCCESS",
  "LOGIN_FAIL",
  "LOGIN_LOCKED",
  "LOGOUT",
  "LOGOUT_ALL",
  "REFRESH_REJECT",
  "PERMISSION_GRANTED",
  "RESOURCE_ACCESS_GRANTED",
  "DATA_SCOPE_RESOLVED",
  "USER_SCOPE_CHECKED",
];

export const AUTH_AUDIT_EVENT_TYPE_LABELS: Record<AuthAuditEventType, string> = {
  LOGIN_SUCCESS: "登录成功",
  LOGIN_FAIL: "登录失败",
  LOGIN_LOCKED: "登录失败（锁定）",
  LOGOUT: "退出登录",
  LOGOUT_ALL: "退出全部登录",
  REFRESH_REJECT: "刷新令牌被拒",
  PERMISSION_GRANTED: "资源权限检查通过",
  RESOURCE_ACCESS_GRANTED: "资源访问授权",
  DATA_SCOPE_RESOLVED: "数据权限范围解析",
  USER_SCOPE_CHECKED: "用户作用域检查通过",
};

/** 操作审计记录（一次管理端写操作或显式 @TraceLog 方法调用）。 */
export interface OperationLog {
  id: string;
  traceId?: string | null;
  occurredAt: string;
  userId?: string | null;
  username?: string | null;
  module: string;
  action: string;
  /** 采集来源：HTTP 方法或 INVOKE（注解切面采集）。 */
  method: string;
  path?: string | null;
  targetType?: string | null;
  targetId?: string | null;
  /** 入参 JSON 脱敏摘要。 */
  paramsDigest?: string | null;
  result: "SUCCESS" | "FAIL";
  errorCode?: string | null;
  clientIp?: string | null;
  userAgent?: string | null;
  costMs?: number | null;
}

/** 认证与授权审计记录（登录/登出/令牌刷新 + 权限检查/资源访问/数据权限/用户作用域事件）。 */
export interface AuthAuditLog {
  id: string;
  traceId?: string | null;
  occurredAt: string;
  eventType: string;
  identifier?: string | null;
  userId?: string | null;
  username?: string | null;
  sessionId?: string | null;
  terminal?: string | null;
  deviceId?: string | null;
  clientIp?: string | null;
  userAgent?: string | null;
  failReason?: string | null;
  /** 资源标识（权限审计事件的资源编码；登录类事件为 null）。 */
  resourceId?: string | null;
  /** 操作结果（granted/denied/resolved 等；登录类事件为 null）。 */
  result?: string | null;
  /** 详情（失败原因或补充说明；登录失败时为失败原因）。 */
  detail?: string | null;
}

/** 运行日志记录（WARN/ERROR 级别，带 traceId）。 */
export interface RuntimeLog {
  id: number;
  occurredAt: string;
  level: string;
  traceId?: string | null;
  service?: string | null;
  logger?: string | null;
  thread?: string | null;
  message?: string | null;
  exception?: string | null;
}

/** 链路视图条目：同一 traceId 下三类事件按时间混排的单条摘要。 */
export interface AuditTraceEntry {
  origin: "OPERATION" | "AUTH" | "RUNTIME";
  occurredAt: string;
  level: string;
  summary: string;
  detail: string;
}

/** 链路视图（24 小时窗口内）。 */
export interface AuditTraceView {
  traceId: string;
  entries: AuditTraceEntry[];
}

/** 当日概览统计。 */
export interface AuditStats {
  operationTotal: number;
  auditSuccessCount: number;
  auditFailCount: number;
  runtimeErrorCount: number;
}

/** 地域维度统计行（按省/市聚合，来自操作/认证两仓储合并）。 */
export interface AuditRegionStat {
  province: string;
  city?: string | null;
  operationCount: number;
  auditCount: number;
  uniqueIpCount: number;
  errorCount: number;
}

/** 操作日志结果筛选项。 */
export const AUDIT_OPERATION_RESULTS = ["SUCCESS", "FAIL"] as const;
export type AuditOperationResult = (typeof AUDIT_OPERATION_RESULTS)[number];

export const AUDIT_OPERATION_RESULT_LABELS: Record<AuditOperationResult, string> = {
  SUCCESS: "成功",
  FAIL: "失败",
};

/** 运行日志级别筛选项。 */
export const AUDIT_RUNTIME_LEVELS = ["WARN", "ERROR"] as const;
export type AuditRuntimeLevel = (typeof AUDIT_RUNTIME_LEVELS)[number];

/** 链路视图来源标签。 */
export const AUDIT_TRACE_ORIGIN_LABELS: Record<AuditTraceEntry["origin"], string> = {
  OPERATION: "操作",
  AUTH: "认证",
  RUNTIME: "运行日志",
};
