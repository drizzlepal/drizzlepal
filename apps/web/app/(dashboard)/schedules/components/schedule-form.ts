import type { Schedule, SchedulePriority, ScheduleStatus } from "@/lib/models";
import { parseScheduleDateTime, toBackendDateTime } from "./date-utils";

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

export function toPayload(form: ScheduleFormState) {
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
