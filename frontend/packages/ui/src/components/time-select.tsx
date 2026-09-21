"use client"

import * as React from "react"

import { cn } from "@workspace/ui/lib/utils"
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select"

export interface TimeSelectProps {
  /**
   * The selected time in "HH:mm" (or "HH:mm:ss" with seconds) format.
   */
  value?: string
  /**
   * Callback fired when the time changes.
   */
  onValueChange?: (value: string) => void
  /**
   * Whether the component is disabled.
   * @default false
   */
  disabled?: boolean
  /**
   * Step for hour options (e.g. 1 = every hour).
   * @default 1
   */
  hourStep?: number
  /**
   * Step for minute options (e.g. 15 = every 15 minutes).
   * @default 1
   */
  minuteStep?: number
  /**
   * Whether to show the seconds selector.
   * @default false
   */
  withSeconds?: boolean
  /**
   * Step for second options.
   * @default 1
   */
  secondStep?: number
  /**
   * Format of the emitted value.
   * @default "HH:mm:ss"
   */
  valueFormat?: "HH:mm" | "HH:mm:ss"
  /**
   * Class name for the root container.
   */
  className?: string
}

function pad(n: number) {
  return String(n).padStart(2, "0")
}

export function TimeSelect({
  value,
  onValueChange,
  disabled = false,
  hourStep = 1,
  minuteStep = 1,
  withSeconds = false,
  secondStep = 1,
  valueFormat = "HH:mm:ss",
  className,
}: TimeSelectProps) {
  const [initialTime] = React.useState(() => new Date())
  const parts = value?.split(":") ?? []
  const hour = parts[0] ?? pad(initialTime.getHours())
  const minute = parts[1] ?? pad(initialTime.getMinutes())
  const second = parts[2] ?? pad(initialTime.getSeconds())

  const hours = React.useMemo(
    () => Array.from({ length: Math.ceil(24 / hourStep) }, (_, i) => pad(i * hourStep)),
    [hourStep]
  )
  const minutes = React.useMemo(
    () => Array.from({ length: Math.ceil(60 / minuteStep) }, (_, i) => pad(i * minuteStep)),
    [minuteStep]
  )
  const seconds = React.useMemo(
    () => Array.from({ length: Math.ceil(60 / secondStep) }, (_, i) => pad(i * secondStep)),
    [secondStep]
  )

  const emit = (h: string, m: string, s: string) =>
    onValueChange?.(valueFormat === "HH:mm" ? `${h}:${m}` : `${h}:${m}:${s}`)

  return (
    <div className={cn("flex items-center gap-1", className)}>
      <Select
        value={hour}
        disabled={disabled}
        onValueChange={(h) => emit(h, minute, second)}
      >
        <SelectTrigger size="sm" className="w-16 justify-center px-0">
          <SelectValue placeholder="时" />
        </SelectTrigger>
        <SelectContent position="popper" align="center" className="max-h-60 w-16 min-w-16">
          {hours.map((h) => (
            <SelectItem key={h} value={h}>
              {h}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
      <span className="text-sm text-muted-foreground">:</span>
      <Select
        value={minute}
        disabled={disabled}
        onValueChange={(m) => emit(hour, m, second)}
      >
        <SelectTrigger size="sm" className="w-16 justify-center px-0">
          <SelectValue placeholder="分" />
        </SelectTrigger>
        <SelectContent position="popper" align="center" className="max-h-60 w-16 min-w-16">
          {minutes.map((m) => (
            <SelectItem key={m} value={m}>
              {m}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
      {withSeconds && (
        <>
          <span className="text-sm text-muted-foreground">:</span>
          <Select
            value={second}
            disabled={disabled}
            onValueChange={(s) => emit(hour, minute, s)}
          >
            <SelectTrigger size="sm" className="w-16 justify-center px-0">
              <SelectValue placeholder="秒" />
            </SelectTrigger>
            <SelectContent position="popper" align="center" className="max-h-60 w-16 min-w-16">
              {seconds.map((s) => (
                <SelectItem key={s} value={s}>
                  {s}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </>
      )}
    </div>
  )
}
