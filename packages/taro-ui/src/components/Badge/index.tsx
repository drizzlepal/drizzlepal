import { View, Text } from "@tarojs/components"
import type { CSSProperties, ReactNode } from "react"
import { cn } from "../../lib/cn"
import "./index.scss"

export type BadgeType = "default" | "primary" | "success" | "warning" | "danger"

export interface BadgeProps {
  /** 显示的数值；number > 99 且 max 设置时显示 max+ */
  count?: number
  max?: number
  dot?: boolean
  type?: BadgeType
  className?: string
  style?: CSSProperties | string
  children?: ReactNode
}

function formatCount(count: number, max: number | undefined): string {
  if (max !== undefined && count > max) return `${max}+`
  return String(count)
}

export function Badge({
  count,
  max,
  dot = false,
  type = "danger",
  className,
  style,
  children,
}: BadgeProps) {
  const show = dot || (count !== undefined && count > 0)
  if (children === undefined) {
    return show ? (
      <View
        className={cn(
          "dp-badge",
          "dp-badge--standalone",
          dot && "dp-badge--dot",
          `dp-badge--${type}`,
          className,
        )}
        style={style}
      >
        {!dot && count !== undefined ? <Text className="dp-badge__text">{formatCount(count, max)}</Text> : null}
      </View>
    ) : null
  }

  return (
    <View className={cn("dp-badge__wrap", className)} style={style}>
      {children}
      {show ? (
        <View
          className={cn(
            "dp-badge",
            dot && "dp-badge--dot",
            `dp-badge--${type}`,
            !dot && count !== undefined && "dp-badge--num",
          )}
        >
          {!dot && count !== undefined ? <Text className="dp-badge__text">{formatCount(count, max)}</Text> : null}
        </View>
      ) : null}
    </View>
  )
}