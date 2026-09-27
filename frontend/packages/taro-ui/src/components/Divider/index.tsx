import { View, Text } from "@tarojs/components"
import type { CSSProperties, ReactNode } from "react"
import { cn } from "../../lib/cn"
import "./index.scss"

export type DividerDashed = boolean

export interface DividerProps {
  dashed?: DividerDashed
  text?: ReactNode
  className?: string
  style?: CSSProperties | string
}

export function Divider({ dashed = false, text, className, style }: DividerProps) {
  if (text === undefined || text === null || text === "") {
    return (
      <View className={cn("dp-divider", dashed && "dp-divider--dashed", className)} style={style} />
    )
  }
  return (
    <View className={cn("dp-divider", "dp-divider--text", className)} style={style}>
      <View className={cn("dp-divider__line", dashed && "dp-divider__line--dashed")} />
      <Text className="dp-divider__text">{text}</Text>
      <View className={cn("dp-divider__line", dashed && "dp-divider__line--dashed")} />
    </View>
  )
}