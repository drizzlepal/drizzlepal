// Schedule application layer - command / query DTOs and form use-case logic
// that bound the schedule domain to HTTP contracts and UI form state.

import { parseScheduleDateTime, toBackendDateTime } from "@workspace/commons/utils/date";
import type { Schedule, SchedulePriority, ScheduleStatus } from "../domain";

export interface SchedulePayload {
  title: string;
  description?: string;
  startTime: string;
  endTime: string;
  allDay?: boolean;
  location?: string;
  priority?: SchedulePriority;
  status?: ScheduleStatus;
  tagIds?: string[];
}

export interface SchedulePageResponse {
  records: Schedule[];
  total: number;
  page: number;
  size: number;
}

export interface ScheduleQuery {
  page?: number;
  size?: number;
  keyword?: string;
  ownerId?: string;
  startTime?: string;
  endTime?: string;
  tagIds?: string[];
}

// ============ Schedule form ============

export interface ScheduleFormState {
  title: string;
  description: string;
  startTime?: Date;
  endTime?: Date;
  allDay: boolean;
  location: string;
  priority: SchedulePriority;
  status: ScheduleStatus;
  tagIds: string[];
}

export const EMPTY_FORM: ScheduleFormState = {
  title: "",
  description: "",
  startTime: undefined,
  endTime: undefined,
  allDay: false,
  location: "",
  priority: "MEDIUM",
  status: "PENDING",
  tagIds: [],
};

export function toFormState(schedule: Schedule): ScheduleFormState {
  return {
    title: schedule.title,
    description: schedule.description ?? "",
    startTime: parseScheduleDateTime(schedule.startTime),
    endTime: parseScheduleDateTime(schedule.endTime),
    allDay: schedule.allDay,
    location: schedule.location ?? "",
    priority: schedule.priority ?? "MEDIUM",
    status: schedule.status ?? "PENDING",
    tagIds: schedule.tags?.map((tag) => tag.id) ?? [],
  };
}

export function toPayload(form: ScheduleFormState): SchedulePayload {
  return {
    title: form.title.trim(),
    description: form.description.trim() || undefined,
    startTime: toBackendDateTime(form.startTime as Date),
    endTime: toBackendDateTime(form.endTime as Date),
    allDay: form.allDay,
    location: form.location.trim() || undefined,
    priority: form.priority,
    status: form.status,
    tagIds: form.tagIds.length > 0 ? form.tagIds : undefined,
  };
}
