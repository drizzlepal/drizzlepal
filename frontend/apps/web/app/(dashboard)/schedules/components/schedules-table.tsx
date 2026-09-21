import { Inbox, MapPin, Pencil, Trash2 } from "lucide-react";
import { Eye } from "lucide-react";
import { TagGroup } from "@workspace/business-ui/components/tag-group";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import { Permission } from "@/components/permission";
import type { Schedule } from "@workspace/domains-schedule/domain";
import { SchedulePriorityBadge as PriorityBadge, ScheduleStatusBadge as StatusBadge } from "@workspace/business-ui/components/schedule-badges";
import { formatDateTime, parseScheduleDateTime } from "@workspace/commons/utils/date";

interface SchedulesTableProps {
  records: Schedule[];
  loading: boolean;
  onView: (schedule: Schedule) => void;
  onEdit: (schedule: Schedule) => void;
  onDelete: (schedule: Schedule) => void;
}

export function SchedulesTable({
  records,
  loading,
  onView,
  onEdit,
  onDelete,
}: SchedulesTableProps) {
  return (
    <Table
      containerClassName="h-full"
      className={records.length === 0 ? "h-full" : undefined}
    >
      <TableHeader>
        <TableRow>
          <TableHead>日程</TableHead>
          <TableHead>时间</TableHead>
          <TableHead>标签</TableHead>
          <TableHead>优先级</TableHead>
          <TableHead>状态</TableHead>
          <TableHead>地点</TableHead>
          <TableHead>创建人</TableHead>
          <TableHead className="text-center" fixedRight>操作</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <DataTableState
          loading={loading}
          isEmpty={records.length === 0}
          colSpan={8}
          emptyTitle="暂无日程"
          emptyDescription="当前筛选下没有可展示的日程，试试调整条件或新建。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((schedule) => (
            <TableRow key={schedule.id}>
              <TableCell>
                <div className="flex min-w-0 max-w-72 flex-col gap-0.5">
                  <span className="truncate font-medium">{schedule.title}</span>
                  {schedule.description ? (
                    <span className="truncate text-xs text-muted-foreground">
                      {schedule.description}
                    </span>
                  ) : null}
                </div>
              </TableCell>
              <TableCell>
                <div className="flex flex-col gap-0.5 whitespace-nowrap text-sm">
                  <span>
                    {formatDateTime(parseScheduleDateTime(schedule.startTime))}
                  </span>
                  <span className="text-xs text-muted-foreground">
                    {schedule.allDay ? "全天" : ""}
                    {schedule.allDay ? " · " : ""}
                    ~ {formatDateTime(parseScheduleDateTime(schedule.endTime))}
                  </span>
                </div>
              </TableCell>
              <TableCell>
                {schedule.tags && schedule.tags.length > 0 ? (
                  <TagGroup tags={schedule.tags} className="max-w-48" />
                ) : (
                  <span className="text-muted-foreground">-</span>
                )}
              </TableCell>
              <TableCell>
                <PriorityBadge priority={schedule.priority} />
              </TableCell>
              <TableCell>
                <StatusBadge status={schedule.status} />
              </TableCell>
              <TableCell>
                {schedule.location ? (
                  <span className="inline-flex items-center gap-1 text-sm text-muted-foreground">
                    <MapPin className="size-3.5 shrink-0" />
                    <span className="max-w-36 truncate">{schedule.location}</span>
                  </span>
                ) : (
                  <span className="text-muted-foreground">-</span>
                )}
              </TableCell>
              <TableCell>
                <span className="font-mono text-xs text-muted-foreground">
                  {schedule.ownerId}
                </span>
              </TableCell>
              <TableCell fixedRight>
                <div className="flex items-center justify-center gap-1">
                  <TableRowAction
                    icon={<Eye />}
                    label="详情"
                    tooltip="详情"
                    onClick={() => onView(schedule)}
                  />
                  <TableRowAction
                    icon={<Pencil />}
                    label="编辑"
                    tooltip="编辑"
                    onClick={() => onEdit(schedule)}
                  />
                  <Permission resource="button.admin.schedules.delete">
                    <TableRowAction
                      icon={<Trash2 />}
                      label="删除"
                      tooltip="删除"
                      className="text-destructive hover:text-destructive"
                      onClick={() => onDelete(schedule)}
                    />
                  </Permission>
                </div>
              </TableCell>
            </TableRow>
          ))}
        </DataTableState>
      </TableBody>
    </Table>
  );
}
