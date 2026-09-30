import { Badge } from "@workspace/ui/components/badge";
import type {
  SchedulePriority,
  ScheduleStatus,
} from "@workspace/domains-schedule/domain";
import {
  SCHEDULE_PRIORITY_LABELS,
  SCHEDULE_STATUS_LABELS,
} from "@workspace/domains-schedule/domain";

const priorityToken: Record<SchedulePriority, string> = {
  LOW: "ui-badge-secondary",
  MEDIUM: "ui-badge-default",
  HIGH: "ui-badge-destructive",
};
const statusToken: Record<ScheduleStatus, string> = {
  PENDING: "ui-badge-secondary",
  IN_PROGRESS: "ui-badge-default",
  COMPLETED: "ui-badge-default",
  CANCELLED: "ui-badge-destructive",
};

export function SchedulePriorityBadge({
  priority,
}: {
  priority: SchedulePriority;
}) {
  return (
    <Badge className={priorityToken[priority]}>
      {SCHEDULE_PRIORITY_LABELS[priority]}
    </Badge>
  );
}
export function ScheduleStatusBadge({ status }: { status: ScheduleStatus }) {
  return (
    <Badge className={statusToken[status]}>
      {SCHEDULE_STATUS_LABELS[status]}
    </Badge>
  );
}
