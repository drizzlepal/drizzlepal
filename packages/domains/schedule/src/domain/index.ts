// Schedule domain - entities, enums and constants - match backend
// domains/schedule contract. Pure domain layer.

/**
 * 「日程相关」标签类别 ID（tag seed 层级：日程相关 cat-schedule，与系统内置同级）。
 * 日程选择/管理标签仅限定该类别子树下的类别与标签。
 */
export const SCHEDULE_TAG_CATEGORY_ID = "cat-schedule";

export type SchedulePriority = "LOW" | "MEDIUM" | "HIGH";

export type ScheduleStatus = "PENDING" | "IN_PROGRESS" | "COMPLETED" | "CANCELLED";

export interface ScheduleTag {
  id: string;
  name: string;
  categoryId: string;
  color: string;
  description?: string | null;
}

export interface ScheduleTagTreeNode {
  id: string;
  name: string;
  parentId: string | null;
  sort: number;
  description?: string | null;
  children: ScheduleTagTreeNode[];
  tags: ScheduleTag[];
}

export interface Schedule {
  id: string;
  ownerId: string;
  title: string;
  description: string;
  startTime: string;
  endTime: string;
  allDay: boolean;
  location: string;
  priority: SchedulePriority;
  status: ScheduleStatus;
  tags?: ScheduleTag[];
}

export const SCHEDULE_PRIORITIES: SchedulePriority[] = ["LOW", "MEDIUM", "HIGH"];

export const SCHEDULE_STATUSES: ScheduleStatus[] = [
  "PENDING",
  "IN_PROGRESS",
  "COMPLETED",
  "CANCELLED",
];

export const SCHEDULE_PRIORITY_LABELS: Record<SchedulePriority, string> = {
  LOW: "低",
  MEDIUM: "中",
  HIGH: "高",
};

export const SCHEDULE_STATUS_LABELS: Record<ScheduleStatus, string> = {
  PENDING: "待开始",
  IN_PROGRESS: "进行中",
  COMPLETED: "已完成",
  CANCELLED: "已取消",
};
