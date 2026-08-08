"use client"

import * as React from "react"
import {
  addDays,
  addMonths,
  format,
  isSameDay,
  isSameMonth,
  startOfMonth,
  startOfToday,
  startOfWeek,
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

export type DatePickerAlign = "left" | "center" | "right"

export interface DatePickerProps
  extends Omit<React.ComponentProps<typeof PopoverContent>, "onSelect" | "align"> {
  /**
   * The selected date.
   */
  value?: Date
  /**
   * Callback fired when the date changes.
   */
  onValueChange?: (value: Date | undefined) => void
  /**
   * The placeholder text when no date is selected.
   * @default "选择日期"
   */
  placeholder?: string
  /**
   * Whether the component is disabled.
   * @default false
   */
  disabled?: boolean
  /**
   * Class name for the trigger button.
   */
  className?: string
  /**
   * Alignment of the selected text inside the trigger button.
   * @default "center"
   */
  align?: DatePickerAlign
  /**
   * Display format for the selected date (date-fns format string).
   * @default "yyyy-MM-dd"
   */
  dateFormat?: string
  /**
   * Custom trigger width in rem. Cannot be smaller than the default width (11).
   */
  width?: number
}

const WEEKDAY_LABELS = ["日", "一", "二", "三", "四", "五", "六"]
const DEFAULT_TRIGGER_WIDTH = 11

export function DatePicker({
  className,
  value,
  onValueChange,
  placeholder = "选择日期",
  disabled = false,
  width,
  align = "center",
  dateFormat = "yyyy-MM-dd",
  ...props
}: DatePickerProps) {
  const [open, setOpen] = React.useState(false)
  const [visibleMonth, setVisibleMonth] = React.useState(() => startOfMonth(new Date()))

  React.useEffect(() => {
    if (open && value) {
      setVisibleMonth(startOfMonth(value))
    }
  }, [open, value])

  const handleDayClick = (day: Date) => {
    onValueChange?.(day)
    setOpen(false)
  }

  const gridStart = startOfWeek(startOfMonth(visibleMonth))
  const cells = Array.from({ length: 42 }, (_, i) => addDays(gridStart, i))

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          variant="outline"
          data-empty={!value}
          disabled={disabled}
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
              !value && "text-muted-foreground"
            )}
          >
            {value ? format(value, dateFormat) : placeholder}
          </span>
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-auto p-0" align="start" {...props}>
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
            <div className="flex flex-1 items-center justify-center text-lg font-semibold text-foreground">
              {format(visibleMonth, "yyyy年M月")}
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
              const inMonth = isSameMonth(day, visibleMonth)
              const today = isSameDay(day, startOfToday())
              const selected = value ? isSameDay(day, value) : false

              return (
                <button
                  key={day.toISOString()}
                  type="button"
                  tabIndex={-1}
                  onClick={() => handleDayClick(day)}
                  className={cn(
                    "relative flex aspect-square w-full select-none items-center justify-center rounded-[var(--neu-radius-md)] text-base font-medium transition-colors",
                    !inMonth && "text-muted-foreground/40",
                    inMonth && !selected && "hover:bg-muted/70",
                    selected &&
                      "bg-primary text-primary-foreground shadow-[0_0.625rem_1.375rem_rgba(0,113,227,0.24)]",
                    today && !selected &&
                      "bg-white/80 text-foreground shadow-[0_0.375rem_1rem_rgba(15,23,42,0.06)] dark:bg-white/10",
                    today && "ring-1 ring-inset ring-ring/30",
                  )}
                >
                  {format(day, "d")}
                </button>
              )
            })}
          </div>
        </div>
      </PopoverContent>
    </Popover>
  )
}
