"use client"

import * as React from "react"
import {
  addDays,
  addMonths,
  format,
  isAfter,
  isBefore,
  isSameDay,
  isSameMonth,
  max,
  min,
  startOfMonth,
  startOfToday,
  startOfWeek,
  subDays,
  subMonths,
} from "date-fns"
import { Calendar as CalendarIcon, ChevronLeft, ChevronRight } from "lucide-react"

import { cn } from "@workspace/ui/lib/utils"
import { Button } from "@workspace/ui/components/button"
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@workspace/ui/components/popover"

export interface DateRange {
  from?: Date
  to?: Date
}

export type DateRangePickerAlign = "left" | "center" | "right"

export interface DateRangePickerProps
  extends Omit<React.ComponentProps<typeof PopoverContent>, "onSelect" | "align"> {
  /**
   * The selected date range.
   */
  value?: DateRange
  /**
   * Callback fired when the date range changes.
   */
  onValueChange?: (value: DateRange | undefined) => void
  /**
   * The placeholder text when no date is selected.
   * @default "选择日期"
   */
  placeholder?: string
  /**
   * Whether to show the presets for quick selection.
   * @default true
   */
  showPresets?: boolean
  /**
   * Custom presets for quick date range selection.
   */
  presets?: {
    label: string
    value: DateRange
  }[]
  /**
   * Callback fired when a preset is clicked.
   * If not provided, default behavior applies.
   */
  onPresetClick?: (preset: { label: string; value: DateRange }) => void
  /**
   * Alignment of the selected text inside the trigger button.
   * @default "center"
   */
  align?: DateRangePickerAlign
  /**
   * Display format for the selected dates (date-fns format string).
   * @default "yyyy-MM-dd"
   */
  dateFormat?: string
  /**
   * Custom trigger width in rem. Cannot be smaller than the default width (16).
   */
  width?: number
}

const WEEKDAY_LABELS = ["日", "一", "二", "三", "四", "五", "六"]
const DEFAULT_TRIGGER_WIDTH = 16

function isInRange(day: Date, range: { from: Date; to: Date }) {
  return !isBefore(day, min([range.from, range.to])) && !isAfter(day, max([range.from, range.to]))
}

export function DateRangePicker({
  className,
  value,
  onValueChange,
  placeholder = "选择日期",
  showPresets = true,
  presets,
  onPresetClick,
  width,
  align = "center",
  dateFormat = "yyyy-MM-dd",
  ...props
}: DateRangePickerProps) {
  const [open, setOpen] = React.useState(false)
  const [visibleMonth, setVisibleMonth] = React.useState(() => startOfMonth(new Date()))
  const [hoverDate, setHoverDate] = React.useState<Date | null>(null)

  React.useEffect(() => {
    if (open && value?.from) {
      setVisibleMonth(startOfMonth(value.from))
      setHoverDate(null)
    }
  }, [open, value?.from])

  const defaultPresets = React.useMemo(() => {
    const today = startOfToday()
    const lastMonth = subMonths(today, 1)

    return [
      {
        label: "今天",
        value: { from: today, to: today },
      },
      {
        label: "昨天",
        value: { from: subDays(today, 1), to: subDays(today, 1) },
      },
      {
        label: "最近7天",
        value: { from: subDays(today, 6), to: today },
      },
      {
        label: "最近30天",
        value: { from: subDays(today, 29), to: today },
      },
      {
        label: "本月",
        value: { from: startOfMonth(today), to: today },
      },
      {
        label: "上月",
        value: { from: startOfMonth(lastMonth), to: subDays(startOfMonth(today), 1) },
      },
      {
        label: "上一工作周",
        value: (() => {
          const dayOfWeek = today.getDay()
          const isFriday = dayOfWeek === 5

          if (isFriday) {
            const lastFriday = subDays(today, 7)
            const thisThursday = subDays(today, 1)
            return { from: lastFriday, to: thisThursday }
          }

          const daysToThursday = dayOfWeek <= 4 ? 4 - dayOfWeek : 11 - dayOfWeek
          const thisThursday = addDays(today, daysToThursday)
          const lastFridayOfLastWeek = addDays(thisThursday, -13)
          return { from: thisThursday, to: lastFridayOfLastWeek }
        })(),
      },
      {
        label: "当前工作周",
        value: (() => {
          const dayOfWeek = today.getDay()
          const isFriday = dayOfWeek === 5

          if (isFriday) {
            const thisFriday = today
            const nextThursday = addDays(today, 6)
            return { from: thisFriday, to: nextThursday }
          }

          const daysToThursday = dayOfWeek <= 4 ? 4 - dayOfWeek : 11 - dayOfWeek
          const thisThursday = addDays(today, daysToThursday)
          const lastFriday = addDays(thisThursday, -6)
          return { from: thisThursday, to: lastFriday }
        })(),
      },
    ]
  }, [])

  const availablePresets = presets ?? defaultPresets

  const handleDayClick = (day: Date) => {
    if (!value?.from) {
      onValueChange?.({ from: day, to: undefined })
      return
    }
    if (!value.to) {
      onValueChange?.(
        isBefore(day, value.from)
          ? { from: day, to: value.from }
          : { from: value.from, to: day },
      )
      setOpen(false)
      return
    }
    onValueChange?.({ from: day, to: undefined })
  }

  const handlePresetClick = (preset: { label: string; value: DateRange }) => {
    if (onPresetClick) {
      onPresetClick(preset)
    } else {
      onValueChange?.(preset.value)
    }
    setOpen(false)
  }

  const formatDateRange = (range: DateRange | undefined) => {
    if (!range?.from) return placeholder
    if (!range?.to) return format(range.from, dateFormat)
    return `${format(range.from, dateFormat)}-${format(range.to, dateFormat)}`
  }

  // Range used for highlighting: a complete selection, or a live preview while picking `to`.
  const activeRange =
    value?.from && !value?.to && hoverDate
      ? { from: value.from, to: hoverDate }
      : value?.from && value?.to
        ? { from: value.from, to: value.to }
        : null

  const renderMonth = (month: Date) => {
    const gridStart = startOfWeek(startOfMonth(month))
    const cells = Array.from({ length: 42 }, (_, i) => addDays(gridStart, i))

    return (
      <div className="flex w-full flex-col gap-2">
        <div className="grid grid-cols-7 gap-1.5">
          {WEEKDAY_LABELS.map((label) => (
            <div
              key={label}
              className="flex h-(--control-h-xs) items-center justify-center text-sm font-semibold text-muted-foreground"
            >
              {label}
            </div>
          ))}
        </div>
        <div className="grid grid-cols-7 gap-1.5">
          {cells.map((day) => {
            const inMonth = isSameMonth(day, month)
            const today = isSameDay(day, startOfToday())
            const inRange = activeRange ? isInRange(day, activeRange) : false
            const isStart = activeRange ? isSameDay(day, activeRange.from) : false
            const isEnd = activeRange ? isSameDay(day, activeRange.to) : false
            const singleSelected = isStart && isEnd

            return (
              <button
                key={day.toISOString()}
                type="button"
                tabIndex={-1}
                onMouseEnter={() => (value?.from && !value?.to ? setHoverDate(day) : undefined)}
                onMouseLeave={() => setHoverDate(null)}
                onClick={() => handleDayClick(day)}
                className={cn(
                  "relative flex aspect-square w-full select-none items-center justify-center rounded-[var(--neu-radius-md)] text-base font-medium transition-colors",
                  !inMonth && "text-muted-foreground/40",
                  inMonth && !inRange && !singleSelected && "hover:bg-muted/70",
                  inRange && !singleSelected && "rounded-none bg-primary/10 text-foreground",
                  isStart && !singleSelected && "rounded-l-[var(--neu-radius-md)] bg-primary text-primary-foreground shadow-[0_0.625rem_1.375rem_rgba(0,113,227,0.24)]",
                  isEnd && !singleSelected && "rounded-r-[var(--neu-radius-md)] bg-primary text-primary-foreground shadow-[0_0.625rem_1.375rem_rgba(0,113,227,0.24)]",
                  singleSelected && "rounded-[var(--neu-radius-md)] bg-primary text-primary-foreground shadow-[0_0.625rem_1.375rem_rgba(0,113,227,0.24)]",
                  today && !inRange && !singleSelected && "bg-white/80 text-foreground shadow-[0_0.375rem_1rem_rgba(15,23,42,0.06)] dark:bg-white/10",
                  today && "ring-1 ring-inset ring-ring/30",
                )}
              >
                {format(day, "d")}
              </button>
            )
          })}
        </div>
      </div>
    )
  }

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          variant="outline"
          data-empty={!value?.from}
          className={cn(
            "justify-start font-normal",
            className
          )}
          style={{ width: `${Math.max(width ?? DEFAULT_TRIGGER_WIDTH, DEFAULT_TRIGGER_WIDTH)}rem` }}
        >
          <CalendarIcon className="mr-2.5 size-5 shrink-0" />
          <span
            className={cn(
              "flex-1 text-center",
              align === "left" && "text-left",
              align === "right" && "text-right",
              !value?.from && "text-muted-foreground"
            )}
          >
            {formatDateRange(value)}
          </span>
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-auto p-0" align="start" {...props}>
        <div className="flex flex-col sm:flex-row">
          {showPresets && (
            <div className="border-b border-border px-3 py-2 sm:border-b-0 sm:border-r">
              <div className="space-y-1">
                {availablePresets.map((preset) => (
                  <Button
                    key={preset.label}
                    variant="ghost"
                    size="sm"
                    className="w-full justify-start font-normal"
                    onClick={() => handlePresetClick(preset)}
                  >
                    {preset.label}
                  </Button>
                ))}
              </div>
            </div>
          )}
          <div className="p-3">
            <div className="mb-2 flex items-center justify-between gap-2">
              <Button
                variant="ghost"
                size="icon"
                className="size-(--control-h-md)"
                onClick={() => setVisibleMonth((m) => subMonths(m, 1))}
              >
                <ChevronLeft className="size-5" />
              </Button>
              <div className="flex flex-1 items-center justify-center gap-5 text-lg font-semibold text-foreground">
                <span>{format(visibleMonth, "yyyy年M月")}</span>
                <span>{format(addMonths(visibleMonth, 1), "yyyy年M月")}</span>
              </div>
              <Button
                variant="ghost"
                size="icon"
                className="size-(--control-h-md)"
                onClick={() => setVisibleMonth((m) => addMonths(m, 1))}
              >
                <ChevronRight className="size-5" />
              </Button>
            </div>
            <div className="flex flex-col gap-3 md:flex-row md:gap-4">
              {renderMonth(visibleMonth)}
              {renderMonth(addMonths(visibleMonth, 1))}
            </div>
          </div>
        </div>
      </PopoverContent>
    </Popover>
  )
}
