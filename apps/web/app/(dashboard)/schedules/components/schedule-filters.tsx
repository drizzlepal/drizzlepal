"use client";

import { useMemo } from "react";
import { Input } from "@workspace/ui/components/input";
import { DateRangePicker } from "@workspace/ui/components/date-range-picker";
import { FilterChipGroup } from "@workspace/ui/components/filter-chip-group";
import { DataTableFilter, DataTableFilterRow, DataTableFilterField } from "@workspace/ui/components/data-table-filter";
import { ScheduleFilter } from "@/lib/schedule-api";
import { ScheduleTagTreeSelect } from "@/components/schedule-tag-tree-select";

interface DateRange {
  from?: Date;
  to?: Date;
}

interface ScheduleFiltersProps {
  filters: ScheduleFilter;
  onFiltersChange: (filters: ScheduleFilter) => void;
}

export function ScheduleFilters({
  filters,
  onFiltersChange,
}: ScheduleFiltersProps) {

  const updateFilter = (
    key: keyof ScheduleFilter,
    value: string | string[] | undefined,
  ) => {
    onFiltersChange({
      ...filters,
      [key]: value,
    });
  };

  const handleKeywordChange = (value: string) => {
    updateFilter("keyword", value || undefined);
  };

  const handleTagChange = (value: string[]) => {
    if (value.length === 0) {
      updateFilter("tagIds", undefined);
    } else {
      updateFilter("tagIds", value);
    }
  };

  const handleDateRangeChange = (range: DateRange | undefined) => {
    const newFilters = { ...filters };
    if (range?.from && range?.to) {
      newFilters.dateRange = {
        start: range.from,
        end: range.to,
      };
    } else {
      delete newFilters.dateRange;
    }
    onFiltersChange(newFilters);
  };

  const dateRangeValue: DateRange | undefined = filters.dateRange?.start
    ? {
      from: filters.dateRange.start,
      to: filters.dateRange.end,
    }
    : undefined;

  const datePresets = useMemo(() => {
    const now = new Date();
    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    const thisWeekStart = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 6);
    const thisMonthStart = new Date(now.getFullYear(), now.getMonth(), 1);
    const lastMonthStart = new Date(now.getFullYear(), now.getMonth() - 1, 1);
    const lastMonthEnd = new Date(now.getFullYear(), now.getMonth(), 0);

    return [
      {
        label: "所有时间",
        value: { from: undefined, to: undefined } as DateRange,
      },
      {
        label: "今天",
        value: {
          from: today,
          to: today,
        },
      },
      {
        label: "最近7天",
        value: {
          from: thisWeekStart,
          to: today,
        },
      },
      {
        label: "最近30天",
        value: {
          from: new Date(now.getFullYear(), now.getMonth(), now.getDate() - 29),
          to: today,
        },
      },
      {
        label: "本月",
        value: {
          from: thisMonthStart,
          to: today,
        },
      },
      {
        label: "上月",
        value: {
          from: lastMonthStart,
          to: lastMonthEnd,
        },
      },
      {
        label: "上一工作周",
        value: (() => {
          const dayOfWeek = now.getDay();
          const daysToThursday = dayOfWeek <= 4 ? (4 - dayOfWeek) : (11 - dayOfWeek);
          const thisThursday = new Date(now.getFullYear(), now.getMonth(), now.getDate() + daysToThursday);
          const lastFriday = new Date(thisThursday.getFullYear(), thisThursday.getMonth(), thisThursday.getDate() - 6);
          const prevFriday = new Date(lastFriday.getFullYear(), lastFriday.getMonth(), lastFriday.getDate() - 7);
          const prevThursday = new Date(lastFriday.getFullYear(), lastFriday.getMonth(), lastFriday.getDate() - 1);
          return { from: prevFriday, to: prevThursday };
        })(),
      },
      {
        label: "当前工作周",
        value: (() => {
          const dayOfWeek = now.getDay();
          if (dayOfWeek === 5) {
            const thisFriday = new Date(now.getFullYear(), now.getMonth(), now.getDate());
            const nextThursday = new Date(now.getFullYear(), now.getMonth(), now.getDate() + 6);
            return { from: thisFriday, to: nextThursday };
          }
          const daysToThursday = dayOfWeek <= 4 ? (4 - dayOfWeek) : (11 - dayOfWeek);
          const thisThursday = new Date(now.getFullYear(), now.getMonth(), now.getDate() + daysToThursday);
          const lastFriday = new Date(now.getFullYear(), now.getMonth(), now.getDate() + daysToThursday - 6);
          return { from: lastFriday, to: thisThursday };
        })(),
      },
    ];
  }, []);

  const handleDatePresetClick = (preset: { label: string; value: DateRange }) => {
    if (preset.label === "所有时间") {
      const newFilters = { ...filters };
      delete newFilters.dateRange;
      onFiltersChange(newFilters);
    } else {
      handleDateRangeChange(preset.value);
    }
  };

  return (
    <DataTableFilter labelWidth="w-12" labelAlign="left">

      <DataTableFilterRow labelWidth="w-12" labelAlign="left">
        <DataTableFilterField label="优先级">
          <FilterChipGroup
            value={filters.priorityTagIds ? filters.priorityTagIds.map((id) => `tag-${id}`) : ["all"]}
            onChange={(val) => {
              const nonAllValues = val.filter((v) => v !== "all");
              if (nonAllValues.length === 0) {
                updateFilter("priorityTagIds", undefined);
              } else {
                const ids = nonAllValues.map((v) => v.replace("tag-", ""));
                updateFilter("priorityTagIds", ids);
              }
            }}
            options={[
              { value: "tag-high", label: "高", render: <div className="flex items-center gap-1.5"><div className="w-2.5 h-2.5 rounded-full bg-red-500" />高</div> },
              { value: "tag-medium", label: "中", render: <div className="flex items-center gap-1.5"><div className="w-2.5 h-2.5 rounded-full bg-yellow-500" />中</div> },
              { value: "tag-low", label: "低", render: <div className="flex items-center gap-1.5"><div className="w-2.5 h-2.5 rounded-full bg-green-500" />低</div> },
            ]}
          />
        </DataTableFilterField>
      </DataTableFilterRow>
      <DataTableFilterRow labelWidth="w-12" labelAlign="left">
        <DataTableFilterField label="状态">
          <FilterChipGroup
            value={filters.statusTagIds ? filters.statusTagIds.map((id) => `tag-${id}`) : ["all"]}
            onChange={(val) => {
              const nonAllValues = val.filter((v) => v !== "all");
              if (nonAllValues.length === 0) {
                updateFilter("statusTagIds", undefined);
              } else {
                const ids = nonAllValues.map((v) => v.replace("tag-", ""));
                updateFilter("statusTagIds", ids);
              }
            }}
            options={[
              { value: "pending", label: "待确认" },
              { value: "confirmed", label: "已确认" },
              { value: "cancelled", label: "已取消" },
              { value: "completed", label: "已完成" },
            ]}
          />
        </DataTableFilterField>
      </DataTableFilterRow>

      <DataTableFilterRow labelWidth="w-12">
        <DataTableFilterField label="关键词">
          <Input
            placeholder="搜索日程..."
            value={filters.keyword || ""}
            onChange={(e) => handleKeywordChange(e.target.value)}
            className="w-60"
          />
        </DataTableFilterField>

        <DataTableFilterField label="标签">
          <ScheduleTagTreeSelect
            value={filters.tagIds || []}
            onChange={handleTagChange}
            placeholder="选择标签"
            disabled={false}
          />
        </DataTableFilterField>

        <DataTableFilterField label="日期">
          <DateRangePicker
            value={dateRangeValue}
            onValueChange={handleDateRangeChange}
            placeholder="选择日期范围"
            className="w-75"
            presets={datePresets}
            onPresetClick={handleDatePresetClick}
          />
        </DataTableFilterField>
      </DataTableFilterRow>
    </DataTableFilter>
  );
}