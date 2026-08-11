"use client";

import { X } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import {
  DateTimeRangePicker,
  type DateTimeRange,
} from "@workspace/ui/components/date-time-range-picker";

interface ScheduleFiltersProps {
  value: DateTimeRange | undefined;
  onValueChange: (next: DateTimeRange | undefined) => void;
  hasActiveFilters: boolean;
  onReset: () => void;
}

export function ScheduleFilters({
  value,
  onValueChange,
  hasActiveFilters,
  onReset,
}: ScheduleFiltersProps) {
  return (
    <div className="flex shrink-0 flex-wrap items-center gap-2">
      <DateTimeRangePicker
        className="h-10"
        width={20}
        dateFormat="yyyy-MM-dd HH:mm"
        value={value}
        onValueChange={onValueChange}
      />
      <Button
        variant="ghost"
        size="icon"
        disabled={!hasActiveFilters}
        onClick={onReset}
        aria-label="重置筛选"
        title="重置筛选"
      >
        <X />
      </Button>
    </div>
  );
}
