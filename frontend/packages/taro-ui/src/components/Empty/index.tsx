import { View, Text, Image } from "@tarojs/components"
import type { CSSProperties, ReactNode } from "react"
import { cn } from "../../lib/cn"
import "./index.scss"

export interface EmptyProps {
  image?: string
  title?: ReactNode
  description?: ReactNode
  className?: string
  style?: CSSProperties | string
  children?: ReactNode
}

export function Empty({ image, title = "暂无数据", description, className, style, children }: EmptyProps) {
  return (
    <View className={cn("dp-empty", className)} style={style}>
      {image ? (
        <Image className="dp-empty__image" src={image} mode="aspectFit" />
      ) : (
        <View className="dp-empty__icon" aria-hidden>
          <View className="dp-empty__icon-box">
            <Text>∅</Text>
          </View>
        </View>
      )}
      <Text className="dp-empty__title">{title}</Text>
      {description ? <Text className="dp-empty__description">{description}</Text> : null}
      {children ? <View className="dp-empty__extra">{children}</View> : null}
    </View>
  )
}