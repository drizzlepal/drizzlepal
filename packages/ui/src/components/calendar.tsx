"use client"

import * as React from "react"
import { ChevronLeftIcon, ChevronRightIcon } from "lucide-react"

import { cn } from "@workspace/ui/lib/utils"
import { Button } from "@workspace/ui/components/button"

export interface CalendarRange {
  from?: Date
  to?: Date
}

export type CalendarValue = Date | CalendarRange | undefined

export interface CalendarProps {
  mode?: "single" | "range"
  selected?: CalendarValue
  onSelect?: (value: CalendarValue) => void
  className?: string
  showOutsideDays?: boolean
  defaultMonth?: Date
  month?: Date
  onMonthChange?: (month: Date) => void
  disabled?: (date: Date) => boolean
  locale?: string
  weekStartsOn?: 0 | 1 | 2 | 3 | 4 | 5 | 6
}

function startOfDay(date: Date): Date {
  const result = new Date(date)
  result.setHours(0, 0, 0, 0)
  return result
}

function startOfMonth(date: Date): Date {
  return new Date(date.getFullYear(), date.getMonth(), 1)
}

function isSameDay(a: Date, b: Date): boolean {
  return (
    a.getFullYear() === b.getFullYear() &&
    a.getMonth() === b.getMonth() &&
    a.getDate() === b.getDate()
  )
}

function addMonths(date: Date, amount: number): Date {
  return new Date(date.getFullYear(), date.getMonth() + amount, 1)
}

function getDaysInMonth(year: number, month: number): number {
  return new Date(year, month + 1, 0).getDate()
}

export function Calendar({
  mode = "single",
  selected,
  onSelect,
  className,
  showOutsideDays = true,
  defaultMonth,
  month,
  onMonthChange,
  disabled,
  locale = "zh-CN",
  weekStartsOn = 0,
}: CalendarProps) {
  const today = React.useMemo(() => startOfDay(new Date()), [])
  const [internalMonth, setInternalMonth] = React.useState(() =>
    startOfMonth(defaultMonth ?? new Date()),
  )
  const [hoverDate, setHoverDate] = React.useState<Date | null>(null)

  const isControlled = month !== undefined
  const viewMonth = isControlled ? startOfMonth(month) : internalMonth

  const changeMonth = React.useCallback(
    (next: Date) => {
      const target = startOfMonth(next)
      if (isControlled) {
        onMonthChange?.(target)
      } else {
        setInternalMonth(target)
      }
    },
    [isControlled, onMonthChange],
  )

  const range = React.useMemo<CalendarRange>(() => {
    if (mode === "single" || !selected) return {}
    if (selected instanceof Date) return { from: selected, to: selected }
    return selected
  }, [mode, selected])

  const rangeFrom = range.from
  const rangeTo = range.to
  const isRangeActive = Boolean(rangeFrom && rangeTo && !isSameDay(rangeFrom, rangeTo))

  const caption = viewMonth.toLocaleDateString(locale, {
    year: "numeric",
    month: "long",
  })

  const weekdayLabels = React.useMemo(() => {
    const base = new Date(2024, 0, 7) // Sunday
    return Array.from({ length: 7 }, (_, index) =>
      new Date(base.getTime() + index * 86_400_000).toLocaleDateString(locale, {
        weekday: "narrow",
      }),
    )
  }, [locale])

  const cells = React.useMemo(() => {
    const year = viewMonth.getFullYear()
    const month = viewMonth.getMonth()
    const firstWeekday = (new Date(year, month, 1).getDay() - weekStartsOn + 7) % 7
    const daysInMonth = getDaysInMonth(year, month)
    const total = Math.ceil((firstWeekday + daysInMonth) / 7) * 7

    return Array.from({ length: total }, (_, index) => {
      const day = index - firstWeekday + 1
      if (day >= 1 && day <= daysInMonth) {
        return { day, month }
      }
      const prevDaysInMonth = getDaysInMonth(year, month - 1)
      if (day < 1) {
        return { day: prevDaysInMonth + day, month: month - 1 }
      }
      return { day: day - daysInMonth, month: month + 1 }
    })
  }, [viewMonth, weekStartsOn])

  const handleSelect = React.useCallback(
    (date: Date) => {
      if (mode === "range") {
        if (!rangeFrom || (rangeFrom && rangeTo)) {
          onSelect?.({ from: date, to: undefined })
        } else {
          const next =
            date < rangeFrom
              ? { from: date, to: rangeFrom }
              : { from: rangeFrom, to: date }
          onSelect?.(next)
        }
        return
      }
      onSelect?.(date)
    },
    [mode, onSelect, rangeFrom, rangeTo],
  )

  const handleClickDay = React.useCallback(
    (cell: { day: number; month: number }) => {
      const date = new Date(viewMonth.getFullYear(), cell.month, cell.day)
      if (disabled?.(date)) return
      if (cell.month !== viewMonth.getMonth()) {
        changeMonth(date)
      }
      handleSelect(startOfDay(date))
    },
    [changeMonth, disabled, handleSelect, viewMonth],
  )

  const previewEnd = React.useMemo(() => {
    if (mode !== "range" || !rangeFrom || rangeTo) return null
    if (!hoverDate) return null
    return hoverDate >= rangeFrom ? hoverDate : null
  }, [mode, rangeFrom, rangeTo, hoverDate])

  return (
    <div
      data-slot="calendar"
      className={cn(
        "w-fit rounded-(--neu-radius-md) border border-border/70 bg-background p-3",
        "shadow-[0_1.125rem_2.625rem_rgba(15,23,42,0.08)] dark:shadow-[0_1.5rem_3rem_rgba(0,0,0,0.34)]",
        className,
      )}
    >
      <div className="flex items-center justify-between">
        <Button
          variant="ghost"
          size="icon"
          className="size-9 select-none"
          aria-label="上个月"
          onClick={() => changeMonth(addMonths(viewMonth, -1))}
        >
          <ChevronLeftIcon className="size-4" />
        </Button>
        <div className="select-none text-sm font-semibold tracking-[-0.01em]">
          {caption}
        </div>
        <Button
          variant="ghost"
          size="icon"
          className="size-9 select-none"
          aria-label="下个月"
          onClick={() => changeMonth(addMonths(viewMonth, 1))}
        >
          <ChevronRightIcon className="size-4" />
        </Button>
      </div>

      <div className="mt-3 grid grid-cols-7">
        {weekdayLabels.map((label, index) => (
          <div
            key={index}
            className="select-none text-center text-[0.6875rem] font-semibold uppercase tracking-[0.08em] text-muted-foreground"
          >
            {label}
          </div>
        ))}
      </div>

      <div className="mt-2 grid grid-cols-7 gap-y-1">
        {cells.map((cell, index) => {
          const date = new Date(viewMonth.getFullYear(), cell.month, cell.day)
          const isOutside = cell.month !== viewMonth.getMonth()
          const isToday = isSameDay(date, today)
          const isDisabled = disabled?.(date) ?? false

          const isSelected =
            mode === "single"
              ? Boolean(selected instanceof Date && isSameDay(selected, date))
              : Boolean(rangeFrom && isSameDay(rangeFrom, date)) ||
                Boolean(rangeTo && isSameDay(rangeTo, date))
          const isStart = Boolean(rangeFrom && isSameDay(rangeFrom, date))
          const isEnd = Boolean(rangeTo && isSameDay(rangeTo, date))
          const isBetween = Boolean(
            rangeFrom &&
              rangeTo &&
              date > rangeFrom &&
              date < rangeTo,
          )
          const isPreviewBetween = Boolean(
            previewEnd &&
              rangeFrom &&
              date > rangeFrom &&
              date < previewEnd,
          )
          const isPreviewEnd = Boolean(
            previewEnd &&
              rangeFrom &&
              isSameDay(previewEnd, date) &&
              !isEnd,
          )
          const showBand = isRangeActive

          if (!showOutsideDays && isOutside) {
            return <div key={index} />
          }

          return (
            <div
              key={index}
              className={cn(
                "relative",
                showBand &&
                  isStart &&
                  "after:absolute after:inset-y-0 after:right-0 after:w-4 after:bg-primary/10",
                showBand &&
                  isEnd &&
                  "after:absolute after:inset-y-0 after:left-0 after:w-4 after:bg-primary/10",
                (isBetween || isPreviewBetween) && "bg-primary/10",
              )}
            >
              <Button
                variant="ghost"
                size="icon"
                aria-label={date.toLocaleDateString(locale)}
                aria-selected={isSelected || undefined}
                disabled={isDisabled}
                data-day={date.toLocaleDateString(locale)}
                data-today={isToday || undefined}
                onClick={() => handleClickDay(cell)}
                onMouseEnter={() => setHoverDate(date)}
                onMouseLeave={() => setHoverDate(null)}
                className={cn(
                  "size-9 select-none rounded-(--neu-radius-xs) p-0 text-[0.8125rem] font-medium",
                  isOutside && "text-muted-foreground opacity-50",
                  isToday &&
                    "text-primary ring-1 ring-primary/40 ring-inset",
                  isDisabled && "text-muted-foreground opacity-40",
                  (isStart || isEnd || isPreviewEnd) &&
                    "bg-primary text-primary-foreground shadow-[0_0.625rem_1.375rem_rgba(0,113,227,0.24)] hover:bg-primary hover:text-primary-foreground",
                  isBetween &&
                    "bg-primary/10 text-foreground hover:bg-accent",
                  isPreviewBetween &&
                    "text-foreground hover:bg-accent",
                  isSelected &&
                    !isStart &&
                    !isEnd &&
                    "bg-primary text-primary-foreground hover:bg-primary hover:text-primary-foreground",
                )}
              >
                {cell.day}
              </Button>
            </div>
          )
        })}
      </div>
    </div>
  )
}
