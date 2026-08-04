// Schedule model types

export type SchedulePriority = "low" | "medium" | "high";

export interface Schedule {
  id: string;
  title: string;
  description: string;
  startTime: Date;
  endTime: Date;
  location: string;
  statusTagId?: string;
  priorityTagId?: string;
  priority?: SchedulePriority;
  tagIds: string[];
  createdAt: Date;
  updatedAt: Date;
  detailCount?: number;
}

export interface ScheduleFilter {
  keyword?: string;
  statusTagId?: string;
  statusTagIds?: string[];
  priorityTagId?: string;
  priorityTagIds?: string[];
  priority?: SchedulePriority | "all";
  tagIds?: string[];
  dateRange?: {
    start: Date;
    end: Date;
  };
  page?: number;
  pageSize?: number;
}

export interface ScheduleListResponse {
  data: Schedule[];
  total: number;
  page: number;
  pageSize: number;
}

export interface ScheduleDetail {
  id: string;
  scheduleId: string;
  title: string;
  description?: string;
  statusTagId?: string;
  createdAt: Date;
  updatedAt: Date;
}
