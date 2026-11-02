// Overview API - composition root: 站长大屏服务端 Action。
//
// 当前阶段为 Mock 数据（后端尚未提供概览统计/地域统计接口），
// 后续后端提供真实接口后，仅需将 serverFetch 调用替换为对应的
// @workspace/domains-*/infrastructure API 即可，无需改动页面组件。

"use server";

import { serverFetch } from "./server/fetch";

export interface OverviewStats {
  totalUsers: number;
  todayLogins: number;
  todayOperations: number;
  todayErrors: number;
  onlineUsers: number;
}

export interface RegionStat {
  province: string;
  city: string | null;
  opCount: number;
  loginCount: number;
  uniqueIpCount: number;
  errorCount: number;
}

export interface RecentOperation {
  id: string;
  occurredAt: string;
  userId: string | null;
  username: string | null;
  module: string;
  action: string;
  path: string | null;
  result: "SUCCESS" | "FAIL";
  clientIp: string | null;
  costMs: number | null;
}

export interface RecentRuntimeLog {
  id: string;
  occurredAt: string;
  level: "WARN" | "ERROR";
  service: string | null;
  logger: string | null;
  message: string;
}

/** 获取站长大屏核心指标（KPI）。 */
export async function fetchOverviewStats(): Promise<OverviewStats | null> {
  try {
    // TODO: 后端提供接口后替换为 serverFetch 调用
    // return serverFetch(`/api/admin/overview/stats`);
    return mockOverviewStats();
  } catch {
    return null;
  }
}

/** 获取按地域维度的统计指标（省/市维度）。 */
export async function fetchRegionStats(): Promise<RegionStat[]> {
  try {
    // TODO: 后端提供接口后替换为 serverFetch 调用
    // return serverFetch(`/api/admin/logs/stats/region`);
    return mockRegionStats();
  } catch {
    return [];
  }
}

/** 获取最近操作日志。 */
export async function fetchRecentOperations(limit = 10): Promise<RecentOperation[]> {
  try {
    // TODO: 后端提供接口后替换为 serverFetch 调用
    // return serverFetch(`/api/admin/overview/recent-operations?limit=${limit}`);
    return mockRecentOperations(limit);
  } catch {
    return [];
  }
}

/** 获取最近运行日志（ERROR/WARN）。 */
export async function fetchRecentRuntimeLogs(limit = 10): Promise<RecentRuntimeLog[]> {
  try {
    // TODO: 后端提供接口后替换为 serverFetch 调用
    // return serverFetch(`/api/admin/overview/recent-runtime?limit=${limit}`);
    return mockRecentRuntimeLogs(limit);
  } catch {
    return [];
  }
}

/* ---------- Mock 数据（开发阶段使用，后续替换为真实接口） ---------- */

function mockOverviewStats(): OverviewStats {
  return {
    totalUsers: 12458,
    todayLogins: 342,
    todayOperations: 12580,
    todayErrors: 23,
    onlineUsers: 156,
  };
}

function mockRegionStats(): RegionStat[] {
  return [
    { province: "浙江省", city: "杭州市", opCount: 3240, loginCount: 89, uniqueIpCount: 45, errorCount: 2 },
    { province: "浙江省", city: "宁波市", opCount: 1850, loginCount: 52, uniqueIpCount: 28, errorCount: 1 },
    { province: "广东省", city: "深圳市", opCount: 2680, loginCount: 76, uniqueIpCount: 38, errorCount: 5 },
    { province: "广东省", city: "广州市", opCount: 2100, loginCount: 61, uniqueIpCount: 32, errorCount: 3 },
    { province: "北京市", city: "北京市", opCount: 1950, loginCount: 68, uniqueIpCount: 35, errorCount: 4 },
    { province: "上海市", city: "上海市", opCount: 1720, loginCount: 54, uniqueIpCount: 29, errorCount: 2 },
    { province: "江苏省", city: "南京市", opCount: 1340, loginCount: 41, uniqueIpCount: 22, errorCount: 1 },
    { province: "四川省", city: "成都市", opCount: 1180, loginCount: 37, uniqueIpCount: 20, errorCount: 0 },
    { province: "湖北省", city: "武汉市", opCount: 950, loginCount: 31, uniqueIpCount: 17, errorCount: 1 },
    { province: "湖南省", city: "长沙市", opCount: 830, loginCount: 27, uniqueIpCount: 15, errorCount: 0 },
  ];
}

function mockRecentOperations(limit: number): RecentOperation[] {
  const results: ("SUCCESS" | "FAIL")[] = ["SUCCESS", "SUCCESS", "SUCCESS", "FAIL"];
  const modules = ["auth", "tag", "schedule", "content", "tool"];
  const actions = ["login", "create", "update", "delete", "page", "findById"];
  const paths = [
    "/api/auth/login",
    "/api/admin/tags",
    "/api/schedules",
    "/api/contents",
    "/api/tools/execute",
  ];
  const ips = ["1.2.3.4", "114.114.114.114", "218.6.200.139", "192.168.1.100", "10.0.0.5"];
  const users = ["admin", "operator", "user_001", "user_002", null];

  const list: RecentOperation[] = [];
  for (let i = 0; i < limit; i++) {
    const result = results[i % results.length]!;
    list.push({
      id: `op-${1000 + i}`,
      occurredAt: new Date(Date.now() - i * 300000).toISOString(),
      userId: users[i % users.length]! ?? null,
      username: users[i % users.length] ?? null,
      module: modules[i % modules.length]!,
      action: actions[i % actions.length]!,
      path: paths[i % paths.length]!,
      result,
      clientIp: ips[i % ips.length]!,
      costMs: Math.floor(Math.random() * 500) + 10,
    });
  }
  return list;
}

function mockRecentRuntimeLogs(limit: number): RecentRuntimeLog[] {
  const levels: ("WARN" | "ERROR")[] = ["WARN", "ERROR", "WARN", "ERROR"];
  const services = ["auth-service", "tag-service", "schedule-service", "content-service"];
  const loggers = [
    "com.drizzlepal.domains.auth.ApplicationService",
    "com.drizzlepal.domains.tag.TagAppService",
    "com.drizzlepal.domains.schedule.ScheduleAppService",
    "com.drizzlepal.domains.content.ContentAppService",
  ];
  const messages = [
    "Redis 连接超时，已切换至本地缓存",
    "数据库查询耗时超过阈值：2.5s",
    "Token 即将过期，建议刷新",
    "外部 API 调用失败，已重试",
    "文件上传大小超出限制",
  ];

  const list: RecentRuntimeLog[] = [];
  for (let i = 0; i < limit; i++) {
    list.push({
      id: `rt-${1000 + i}`,
      occurredAt: new Date(Date.now() - i * 600000).toISOString(),
      level: levels[i % levels.length]!,
      service: services[i % services.length]!,
      logger: loggers[i % loggers.length]!,
      message: messages[i % messages.length]!,
    });
  }
  return list;
}
