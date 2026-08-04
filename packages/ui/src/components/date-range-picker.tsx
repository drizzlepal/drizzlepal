"use client"

import * as React from "react"
import { format } from "date-fns"
import { Calendar as CalendarIcon } from "lucide-react"
import type { DateRange as DayPickerDateRange } from "react-day-picker"

import { cn } from "@workspace/ui/lib/utils"
import { Button } from "@workspace/ui/components/button"
import { Calendar } from "@workspace/ui/components/calendar"
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@workspace/ui/components/popover"

export interface DateRange {
  from?: Date
  to?: Date
}

function toDayPickerRange(range?: DateRange): DayPickerDateRange | undefined {
  if (!range) return undefined
  return {
    from: range.from,
    to: range.to,
  }
}

export interface DateRangePickerProps
  extends Omit<React.ComponentProps<typeof PopoverContent>, "onSelect"> {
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
   * The date picker configuration.
   */
  datePickerProps?: React.ComponentProps<typeof Calendar>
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
}

export function DateRangePicker({
  className,
  value,
  onValueChange,
  placeholder = "选择日期",
  datePickerProps,
  showPresets = true,
  presets,
  onPresetClick,
  ...props
}: DateRangePickerProps) {
  const [open, setOpen] = React.useState(false)

  const defaultPresets = React.useMemo(() => {
    const now = new Date()
    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
    const yesterday = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 1)
    const thisWeekStart = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 6)
    const thisMonthStart = new Date(now.getFullYear(), now.getMonth(), 1)
    const lastMonthStart = new Date(now.getFullYear(), now.getMonth() - 1, 1)
    const lastMonthEnd = new Date(now.getFullYear(), now.getMonth(), 0)

    const dayOfWeek = now.getDay()
    const daysToThisFriday = dayOfWeek <= 5 ? (5 - dayOfWeek) : (12 - dayOfWeek)
    const thisFriday = new Date(now.getFullYear(), now.getMonth(), now.getDate() + daysToThisFriday)
    const lastFriday = new Date(now.getFullYear(), now.getMonth(), now.getDate() + daysToThisFriday - 7)

    return [
      {
        label: "今天",
        value: {
          from: today,
          to: today,
        },
      },
      {
        label: "昨天",
        value: {
          from: yesterday,
          to: yesterday,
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
          const dayOfWeek = now.getDay()
          const isFriday = dayOfWeek === 5

          if (isFriday) {
            const lastFriday = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 7)
            const thisThursday = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 1)
            return { from: lastFriday, to: thisThursday }
          }

          const daysToThursday = dayOfWeek <= 4 ? (4 - dayOfWeek) : (11 - dayOfWeek)
          const thisThursday = new Date(now.getFullYear(), now.getMonth(), now.getDate() + daysToThursday)
          const lastFridayOfLastWeek = new Date(now.getFullYear(), now.getMonth(), now.getDate() + daysToThursday - 13)
          return { from: thisThursday, to: lastFridayOfLastWeek }
        })(),
      },
      {
        label: "当前工作周",
        value: (() => {
          const dayOfWeek = now.getDay()
          const isFriday = dayOfWeek === 5

          if (isFriday) {
            const thisFriday = new Date(now.getFullYear(), now.getMonth(), now.getDate())
            const nextThursday = new Date(now.getFullYear(), now.getMonth(), now.getDate() + 6)
            return { from: thisFriday, to: nextThursday }
          }

          const daysToThursday = dayOfWeek <= 4 ? (4 - dayOfWeek) : (11 - dayOfWeek)
          const thisThursday = new Date(now.getFullYear(), now.getMonth(), now.getDate() + daysToThursday)
          const lastFriday = new Date(now.getFullYear(), now.getMonth(), now.getDate() + daysToThursday - 6)
          return { from: thisThursday, to: lastFriday }
        })(),
      },
    ]
  }, [])

  const availablePresets = presets ?? defaultPresets

  const handleSelect = (range: DayPickerDateRange | undefined) => {
    const converted: DateRange = {
      from: range?.from,
      to: range?.to,
    }
    onValueChange?.(converted)
    if (range?.from && range?.to) {
      setOpen(false)
    }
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
    if (!range?.to) return format(range.from, "PPP")
    return `${format(range.from, "PPP")} - ${format(range.to, "PPP")}`
  }

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          variant="outline"
          data-empty={!value?.from}
          className={cn(
            "w-70 justify-start text-left font-normal data-[empty=true]:text-muted-foreground",
            className
          )}
        >
          <CalendarIcon className="mr-2 h-4 w-4" />
          {formatDateRange(value)}
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-auto p-0" align="start" {...props}>
        <div className="flex flex-col sm:flex-row">
          {showPresets && (
            <div className="border-b border-border sm:border-b-0 sm:border-r px-3 py-2">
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
          <Calendar
            mode="range"
            selected={toDayPickerRange(value) as never}
            onSelect={handleSelect as never}
            numberOfMonths={2}
            {...datePickerProps}
          />
        </div>
      </PopoverContent>
    </Popover>
  )
}
