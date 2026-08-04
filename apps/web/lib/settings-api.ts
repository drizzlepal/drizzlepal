import { axiosClient } from "./client";

export interface SystemSettings {
  defaultScheduleStatusTagId?: string;
  defaultSchedulePriorityTagId?: string;
}

export interface ScheduleSettings {
  defaultStatusTagId?: string;
  defaultPriorityTagId?: string;
  finalStatusTagIds?: string[];
  allowedTagCategoryIds?: string[];
}

export async function getScheduleSettings(): Promise<ScheduleSettings> {
  const response = await axiosClient.get<ScheduleSettings>("/settings/schedule");
  return response.data;
}

export async function updateScheduleSettings(
  settings: Partial<ScheduleSettings>,
): Promise<ScheduleSettings> {
  const response = await axiosClient.patch<ScheduleSettings>(
    "/settings/schedule",
    settings,
  );
  return response.data;
}
