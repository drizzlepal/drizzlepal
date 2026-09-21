// Schedule infrastructure - HTTP request definitions for personal
// (/schedules) + admin (/admin/schedules) endpoints. Backend:
// domains/schedule controller/*.

import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type { Schedule, ScheduleTagTreeNode } from "../domain";
import type { SchedulePageResponse, SchedulePayload, ScheduleQuery } from "../application";

export function createScheduleApi(request: ApiRequest) {
  return {
    // ============ Admin 日程管理 ============

    fetchSchedulePage: (query?: ScheduleQuery) =>
      request<SchedulePageResponse>(
        `/admin/schedules${toQueryString({
          page: query?.page ?? 1,
          size: query?.size ?? 20,
          ...(query?.keyword ? { keyword: query.keyword } : {}),
          ...(query?.ownerId ? { ownerId: query.ownerId } : {}),
          ...(query?.startTime ? { startTime: query.startTime } : {}),
          ...(query?.endTime ? { endTime: query.endTime } : {}),
          ...(query?.tagIds?.length ? { tagIds: query.tagIds.join(",") } : {}),
        })}`,
      ),

    fetchScheduleTagTree: () => request<ScheduleTagTreeNode[]>("/schedules/tags/tree"),

    fetchScheduleById: (id: string) => request<Schedule>(`/admin/schedules/${id}`),

    deleteAdminSchedule: async (id: string) => {
      await request<void>(`/admin/schedules/${id}`, { method: "DELETE" });
    },

    // ============ 个人日程 ============

    createSchedule: (payload: SchedulePayload) =>
      request<Schedule>("/schedules", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateSchedule: (id: string, payload: SchedulePayload) =>
      request<Schedule>(`/schedules/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteSchedule: async (id: string) => {
      await request<void>(`/schedules/${id}`, { method: "DELETE" });
    },
  };
}

export type { Schedule, ScheduleTagTreeNode };
