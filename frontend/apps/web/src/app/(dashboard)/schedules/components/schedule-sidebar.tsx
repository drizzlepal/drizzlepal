"use client";

import * as React from "react";
import { CalendarClock } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import {
  Calendar,
  type CalendarValue,
} from "@workspace/ui/components/calendar";
import type { DateTimeRange } from "@workspace/ui/components/date-time-range-picker";
import { formatDate } from "@workspace/commons/utils/date";

interface ScheduleSidebarProps {
  value: DateTimeRange | undefined;
  onValueChange: (next: DateTimeRange | undefined) => void;
}

export function ScheduleSidebar({ value, onValueChange }: ScheduleSidebarProps) {
  const [month, setMonth] = React.useState<Date>(() => new Date());

  const from = value?.from;
  const to = value?.to;

  const summary = from
    ? to && to.getTime() !== from.getTime()
      ? `${formatDate(from)} ~ ${formatDate(to)}`
      : formatDate(from)
    : "未筛选日期";

  const handleCalendarChange = React.useCallback(
    (next: CalendarValue) => {
      if (!next) {
        onValueChange(undefined);
        return;
      }
      if (next instanceof Date) {
        onValueChange({ from: next, to: next });
        return;
      }
      onValueChange({ from: next.from, to: next.to });
    },
    [onValueChange],
  );

  const goToday = React.useCallback(() => {
    setMonth(new Date());
  }, []);

  const clearFilter = React.useCallback(() => {
    onValueChange(undefined);
  }, [onValueChange]);

  return (
    <aside className="flex w-80 shrink-0 flex-col">
      <div className="rounded-(--neu-radius-md) border border-border/70 bg-card/70 p-4 shadow-sm backdrop-blur">
        <div className="flex items-center justify-between gap-3">
          <div>
            <h2 className="flex items-center gap-2 text-base font-semibold tracking-[-0.02em]">
              <CalendarClock className="size-4 text-primary" />
              日程日历
            </h2>
            <p className="mt-1 text-xs text-muted-foreground">
              点击日期筛选当日日程
            </p>
          </div>
          <Button variant="outline" size="sm" onClick={goToday}>
            今天
          </Button>
        </div>

        <div className="mt-4 flex justify-center">
          <Calendar
            mode="range"
            selected={value}
            onSelect={handleCalendarChange}
            month={month}
            onMonthChange={setMonth}
            showOutsideDays={false}
          />
        </div>

        <div className="mt-4 flex items-center justify-between gap-2 border-t border-border/60 pt-3">
          <div className="min-w-0">
            <div className="text-[0.6875rem] font-medium uppercase tracking-[0.08em] text-muted-foreground">
              当前筛选
            </div>
            <div className="mt-0.5 truncate text-sm font-medium">
              {summary}
            </div>
          </div>
          {from ? (
            <Button
              variant="ghost"
              size="sm"
              className="shrink-0 text-muted-foreground"
              onClick={clearFilter}
            >
              清除
            </Button>
          ) : null}
        </div>
      </div>
    </aside>
  );
}
