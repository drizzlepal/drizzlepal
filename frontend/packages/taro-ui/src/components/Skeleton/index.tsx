import { View } from "@tarojs/components"
import type { CSSProperties } from "react"
import { cn } from "../../lib/cn"
import "./index.scss"

export interface SkeletonProps {
  /** 行数（段落型） */
  rows?: number
  /** 行高度 */
  rowHeight?: number
  /** 是否显示标题骨架 */
  title?: boolean
  /** 是否显示头像骨架 */
  avatar?: boolean
  animated?: boolean
  className?: string
  style?: CSSProperties | string
}

export function Skeleton({
  rows = 3,
  rowHeight = 32,
  title = false,
  avatar = false,
  animated = true,
  className,
  style,
}: SkeletonProps) {
  return (
    <View className={cn("dp-skeleton", animated && "dp-skeleton--animated", className)} style={style}>
      <View className="dp-skeleton__main">
        {title ? <View className="dp-skeleton__title dp-skeleton__block" style={{ width: "40%" } as CSSProperties} /> : null}
        {Array.from({ length: rows }).map((_, i) => (
          <View
            key={i}
            className="dp-skeleton__row dp-skeleton__block"
            style={
              {
                height: `${rowHeight}px`,
                width: i === rows - 1 ? "60%" : "100%",
              } as CSSProperties
            }
          />
        ))}
      </View>
      {avatar ? <View className="dp-skeleton__avatar dp-skeleton__block" /> : null}
    </View>
  )
}