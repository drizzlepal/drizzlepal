import { View, Text } from "@tarojs/components"
import type { CSSProperties } from "react"
import { cn } from "../../lib/cn"
import "./index.scss"

export type LoadingColor = "default" | "primary" | "white"
export type LoadingSize = "sm" | "md" | "lg"

export interface LoadingProps {
  size?: LoadingSize
  color?: LoadingColor | string
  className?: string
  style?: CSSProperties | string
  text?: string
}

export function Loading({ size = "md", color = "primary", className, style, text }: LoadingProps) {
  const dotColor = color === "white" ? "#ffffff" : (color === "primary" ? "inherit" : color)
  return (
    <View className={cn("dp-loading", `dp-loading--${size}`, className)} style={style}>
      <View className="dp-loading__spinner" style={dotColor ? { color: dotColor } : undefined}>
        {[0, 1, 2, 3, 4, 5, 6, 7].map((i) => (
          <View key={i} className={`dp-loading__dot dp-loading__dot--${i}`} />
        ))}
      </View>
      {text ? <Text className="dp-loading__text">{text}</Text> : null}
    </View>
  )
}