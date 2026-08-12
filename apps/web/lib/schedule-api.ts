// Schedule API module - personal (/api/schedules) + admin (/api/admin/schedules)
// Backend: backend/domains/schedule .../controller/*.java
//
// "use server": runs on the Next.js server using the httpOnly session cookie.

"use server";

import type {
  Schedule,
  SchedulePageResponse,
  SchedulePayload,
  ScheduleQuery,
  ScheduleTagTreeNode,
} from "./models";
import { serverFetch, toQueryString } from "./server/fetch";

export type {
  Schedule,
  SchedulePageResponse,
  SchedulePayload,
  ScheduleQuery,
  ScheduleTagTreeNode,
};

// ============ Admin 日程管理 ============

export async function fetchSchedulePage(
  query?: ScheduleQuery,
): Promise<SchedulePageResponse> {
  return serverFetch<SchedulePageResponse>(
    `/admin/schedules${toQueryString({
      page: query?.page ?? 1,
      size: query?.size ?? 20,
      ...(query?.keyword ? { keyword: query.keyword } : {}),
      ...(query?.ownerId ? { ownerId: query.ownerId } : {}),
      ...(query?.startTime ? { startTime: query.startTime } : {}),
      ...(query?.endTime ? { endTime: query.endTime } : {}),
      ...(query?.tagIds?.length ? { tagIds: query.tagIds.join(",") } : {}),
    })}`,
  );
}

export async function fetchScheduleTagTree(): Promise<ScheduleTagTreeNode[]> {
  return serverFetch<ScheduleTagTreeNode[]>(`/schedules/tags/tree`);
}

export async function fetchScheduleById(id: string): Promise<Schedule> {
  return serverFetch<Schedule>(`/admin/schedules/${id}`);
}

export async function deleteAdminSchedule(id: string): Promise<void> {
  await serverFetch<void>(`/admin/schedules/${id}`, { method: "DELETE" });
}

// ============ 个人日程 ============

export async function createSchedule(
  payload: SchedulePayload,
): Promise<Schedule> {
  return serverFetch<Schedule>("/schedules", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updateSchedule(
  id: string,
  payload: SchedulePayload,
): Promise<Schedule> {
  return serverFetch<Schedule>(`/schedules/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export async function deleteSchedule(id: string): Promise<void> {
  await serverFetch<void>(`/schedules/${id}`, { method: "DELETE" });
}
