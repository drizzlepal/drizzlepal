import { Badge } from "@workspace/ui/components/badge";
import { cn } from "@workspace/ui/lib/utils";
import { SCHEDULE_PRIORITY_LABELS, SCHEDULE_STATUS_LABELS } from "@workspace/domains-schedule/domain";
import type { SchedulePriority, ScheduleStatus } from "@workspace/domains-schedule/domain";

const PRIORITY_STYLES: Record<SchedulePriority, string> = {
  LOW: "border-gray-500/35 bg-gray-500/12 text-gray-600 dark:border-gray-400/35 dark:bg-gray-400/12 dark:text-gray-400",
  MEDIUM: "border-primary/35 bg-primary/12 text-primary",
  HIGH: "border-destructive/35 bg-destructive/12 text-destructive",
};

const STATUS_STYLES: Record<ScheduleStatus, string> = {
  PENDING: "border-gray-500/35 bg-gray-500/12 text-gray-600 dark:border-gray-400/35 dark:bg-gray-400/12 dark:text-gray-400",
  IN_PROGRESS: "border-primary/35 bg-primary/12 text-primary",
  COMPLETED:
    "border-emerald-600/35 bg-emerald-600/12 text-emerald-700 dark:border-emerald-400/35 dark:bg-emerald-400/12 dark:text-emerald-400",
  CANCELLED: "border-destructive/35 bg-destructive/12 text-destructive",
};

export function PriorityBadge({ priority }: { priority: SchedulePriority }) {
  return (
    <Badge className={cn(PRIORITY_STYLES[priority])}>
      {SCHEDULE_PRIORITY_LABELS[priority]}
    </Badge>
  );
}

export function StatusBadge({ status }: { status: ScheduleStatus }) {
  return (
    <Badge className={cn(STATUS_STYLES[status])}>
      {SCHEDULE_STATUS_LABELS[status]}
    </Badge>
  );
}
