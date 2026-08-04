"use client";

import { useState, useEffect } from "react";
import { Schedule } from "@/lib/schedule-api";
import { fetchTagCategories, fetchTags, type Tag } from "@/lib/tag-api";
import { Calendar } from "@workspace/ui/components/calendar";
import { Badge } from "@workspace/ui/components/badge";
import { Card } from "@workspace/ui/components/card";
import {
  Tooltip,
  TooltipContent,
  TooltipProvider,
  TooltipTrigger,
} from "@workspace/ui/components/tooltip";
import { cn } from "@workspace/ui/lib/utils";
import { getColorValue } from "@workspace/ui/lib/color-utils";

interface ScheduleCalendarProps {
  schedules: Schedule[];
  loading?: boolean;
  onDateRangeChange?: (range: { start: Date; end: Date }) => void;
}

export function ScheduleCalendar({ 
  schedules, 
  loading = false,
  onDateRangeChange,
}: ScheduleCalendarProps) {
  const [date, setDate] = useState<Date>(new Date());
  const [tags, setTags] = useState<Tag[]>([]);
  const [priorityTags, setPriorityTags] = useState<Tag[]>([]);

  useEffect(() => {
    fetchTags({ pageSize: 500 }).then((response) => {
      setTags(response.data as Tag[]);
    });
    fetchTagCategories({ pageSize: 100 })
      .then((catRes) => {
        const categories = (catRes.data || []) as { id: string; slug: string }[];
        const priorityCategory = categories.find((c) => c.slug === "日程优先级");
        if (priorityCategory) {
          return fetchTags({ categoryId: priorityCategory.id, pageSize: 100 });
        }
        return null;
      })
      .then((tagRes) => {
        if (tagRes) {
          setPriorityTags((tagRes.data || []) as Tag[]);
        }
      })
      .catch(console.error);
  }, []);

  const getTagById = (id: string): Tag | undefined => {
    return tags.find((t) => t.id === id);
  };

  const getPriorityTagById = (id: string): Tag | undefined => {
    return priorityTags.find((t) => t.id === id);
  };

  // Get schedules for the selected date
  const selectedDateSchedules = schedules.filter((schedule) => {
    const scheduleDate = new Date(schedule.startTime);
    return (
      scheduleDate.getFullYear() === date.getFullYear() &&
      scheduleDate.getMonth() === date.getMonth() &&
      scheduleDate.getDate() === date.getDate()
    );
  });

  // Get all dates that have schedules (for calendar markers)
  const scheduleDates = schedules.map((s) => new Date(s.startTime));

  const handleDateChange = (newDate: Date | undefined) => {
    if (!newDate) return;
    setDate(newDate);
    if (onDateRangeChange) {
      const start = new Date(newDate.getFullYear(), newDate.getMonth(), 1);
      const end = new Date(newDate.getFullYear(), newDate.getMonth() + 1, 0);
      onDateRangeChange({ start, end });
    }
  };

  return (
    <TooltipProvider>
      <div className="flex flex-col lg:flex-row gap-6">
        <div className="shrink-0">
          <Calendar
            mode="single"
            selected={date}
            onSelect={handleDateChange}
            className="rounded-md border"
            modifiers={{
              hasSchedule: scheduleDates.map((d) => new Date(d)),
            }}
            modifiersStyles={{
              hasSchedule: {
                fontWeight: "bold",
                textDecoration: "underline",
              },
            }}
          />
        </div>

        <div className="flex-1">
          <h3 className="text-lg font-semibold mb-4">
            {date.toLocaleDateString("zh-CN", {
              year: "numeric",
              month: "long",
              day: "numeric",
            })}{" "}
            - 日程
          </h3>

          {loading ? (
            <div className="flex items-center justify-center h-32 text-muted-foreground">
              加载中...
            </div>
          ) : selectedDateSchedules.length === 0 ? (
            <div className="flex items-center justify-center h-32 text-muted-foreground border border-dashed rounded-lg">
              暂无日程
            </div>
          ) : (
            <div className="space-y-3">
              {selectedDateSchedules.map((schedule) => (
                <Card
                  key={schedule.id}
                  className="p-4 border-l-4"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-2 mb-1">
                        <span
                          className={cn("w-2 h-2 rounded-full")}
                          style={{
                            backgroundColor: schedule.priorityTagId
                              ? getColorValue(getPriorityTagById(schedule.priorityTagId)?.color || "#888")
                              : "#888",
                          }}
                        />
                        <h4 className="font-medium truncate">
                          {schedule.title}
                        </h4>
                      </div>
                      <p className="text-sm text-muted-foreground line-clamp-1 mb-2">
                        {schedule.description}
                      </p>
                      <div className="flex items-center gap-3 text-xs text-muted-foreground">
                        <span>
                          {new Date(schedule.startTime).toLocaleTimeString(
                            "zh-CN",
                            { hour: "2-digit", minute: "2-digit" },
                          )}
                          -
                          {new Date(schedule.endTime).toLocaleTimeString(
                            "zh-CN",
                            { hour: "2-digit", minute: "2-digit" },
                          )}
                        </span>
                        <span>📍 {schedule.location}</span>
                      </div>
                    </div>
                    <div className="flex flex-col items-end gap-1">
                      {schedule.statusTagId && (
                        <Badge variant="outline" className="text-xs">
                          {getTagById(schedule.statusTagId)?.name || "-"}
                        </Badge>
                      )}
                      <div className="flex gap-1">
                        {schedule.tagIds && schedule.tagIds.length > 0 ? (
                          schedule.tagIds.map((tagId) => {
                            const tag = getTagById(tagId);
                            if (!tag) return null;
                            return (
                              <Tooltip key={tagId}>
                                <TooltipTrigger asChild>
                                  <span
                                    className="w-3 h-3 rounded-full inline-block cursor-help"
                                    style={{ backgroundColor: tag.color }}
                                  />
                                </TooltipTrigger>
                                <TooltipContent>
                                  <p>{tag.name}</p>
                                </TooltipContent>
                              </Tooltip>
                            );
                          })
                        ) : (
                          <span className="text-muted-foreground text-xs">
                            -
                          </span>
                        )}
                      </div>
                    </div>
                  </div>
                </Card>
              ))}
            </div>
          )}
        </div>
      </div>
    </TooltipProvider>
  );
}
