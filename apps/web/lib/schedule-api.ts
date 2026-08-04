// Schedule API module

import type { Schedule, ScheduleDetail, ScheduleFilter, ScheduleListResponse } from "./models";
import { axiosClient } from "./client";

// Re-export types for backward compatibility
export type { Schedule, ScheduleDetail, ScheduleFilter, ScheduleListResponse };
export type { SchedulePriority } from "./models";

/**
 * Fetch schedules with optional filters
 */
export async function fetchSchedules(
  filter?: ScheduleFilter,
): Promise<ScheduleListResponse> {
  const params: Record<string, unknown> = { ...filter };
  
  if (filter?.dateRange) {
    // Start date: beginning of day (00:00:00)
    const startOfDay = new Date(filter.dateRange.start);
    startOfDay.setHours(0, 0, 0, 0);
    params.startDate = startOfDay.getTime();
    
    // End date: end of day (23:59:59.999)
    const endOfDay = new Date(filter.dateRange.end);
    endOfDay.setHours(23, 59, 59, 999);
    params.endDate = endOfDay.getTime();
    
    delete params.dateRange;
  }
  
  // Strip "tag-" prefix from tagIds (frontend uses prefix to distinguish tags from categories)
  if (filter?.tagIds && filter.tagIds.length > 0) {
    params.tagIds = filter.tagIds.map((id) => 
      id.startsWith("tag-") ? id.replace("tag-", "") : id
    );
  }
  
  const response = await axiosClient.get<ScheduleListResponse>("/schedules", {
    params,
  });
  return response.data;
}

/**
 * Create a new schedule
 */
export async function createSchedule(
  schedule: Omit<Schedule, "id" | "createdAt" | "updatedAt">,
): Promise<Schedule> {
  const response = await axiosClient.post<Schedule>("/schedules", schedule);
  return response.data;
}

/**
 * Update an existing schedule
 */
export async function updateSchedule(
  id: string,
  updates: Partial<Schedule>,
): Promise<Schedule> {
  const response = await axiosClient.patch<Schedule>(
    `/schedules/${id}`,
    { id, ...updates },
  );
  return response.data;
}

/**
 * Delete a schedule
 */
export async function deleteSchedule(id: string): Promise<void> {
  await axiosClient.delete(`/schedules/${id}`);
}

/**
 * Fetch schedule details for a specific schedule
 */
export async function fetchScheduleDetails(
  scheduleId: string,
): Promise<ScheduleDetail[]> {
  const response = await axiosClient.get<ScheduleDetail[]>(
    "/schedules/details",
    { params: { scheduleId } },
  );
  return response.data;
}

/**
 * Create a new schedule detail
 */
export async function createScheduleDetail(
  scheduleId: string,
  detail: Omit<ScheduleDetail, "id" | "scheduleId" | "createdAt" | "updatedAt">,
): Promise<ScheduleDetail> {
  const response = await axiosClient.post<ScheduleDetail>(
    "/schedules/details",
    { scheduleId, ...detail },
  );
  return response.data;
}

/**
 * Update an existing schedule detail
 */
export async function updateScheduleDetail(
  scheduleId: string,
  detailId: string,
  updates: Partial<Omit<ScheduleDetail, "id" | "scheduleId" | "createdAt" | "updatedAt">>,
): Promise<ScheduleDetail> {
  const response = await axiosClient.patch<ScheduleDetail>(
    `/schedules/details/${detailId}`,
    updates,
  );
  return response.data;
}

/**
 * Delete a schedule detail
 */
export async function deleteScheduleDetail(
  scheduleId: string,
  detailId: string,
): Promise<void> {
  await axiosClient.delete(`/schedules/details/${detailId}`);
}
