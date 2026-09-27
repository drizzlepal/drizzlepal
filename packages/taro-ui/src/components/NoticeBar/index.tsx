import { View, Text } from "@tarojs/components"
import type { CSSProperties, ReactNode } from "react"
import { cn } from "../../lib/cn"
import "./index.scss"

export type NoticeBarType = "info" | "warning" | "danger"

export interface NoticeBarProps {
  type?: NoticeBarType
  text?: ReactNode
  leftIcon?: ReactNode
  closable?: boolean
  scrollable?: boolean
  className?: string
  style?: CSSProperties | string
  onClose?: () => void
}

export function NoticeBar({
  type = "info",
  text,
  leftIcon,
  closable = false,
  scrollable = false,
  className,
  style,
  onClose,
}: NoticeBarProps) {
  return (
    <View className={cn("dp-notice", `dp-notice--${type}`, className)} style={style}>
      {leftIcon !== undefined ? <View className="dp-notice__icon">{leftIcon}</View> : null}
      <View className={cn("dp-notice__content", scrollable && "dp-notice__content--scroll")}>
        <Text className="dp-notice__text">{text}</Text>
      </View>
      {closable ? (
        <View
          className="dp-notice__close"
          hoverClass="dp-notice__close--hover"
          onTap={(e) => {
            e.stopPropagation()
            onClose?.()
          }}
        >
          ×
        </View>
      ) : null}
    </View>
  )
}