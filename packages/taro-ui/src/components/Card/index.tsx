import { View } from "@tarojs/components"
import type { CSSProperties, ReactNode } from "react"
import { cn } from "../../lib/cn"
import "./index.scss"

export interface CardProps {
  title?: ReactNode
  extra?: ReactNode
  bordered?: boolean
  shadowed?: boolean
  className?: string
  bodyClassName?: string
  style?: CSSProperties | string
  bodyStyle?: CSSProperties | string
  children?: ReactNode
  footer?: ReactNode
}

export function Card({
  title,
  extra,
  bordered = true,
  shadowed = false,
  className,
  bodyClassName,
  style,
  bodyStyle,
  children,
  footer,
}: CardProps) {
  return (
    <View
      className={cn(
        "dp-card",
        bordered && "dp-card--bordered",
        shadowed && "dp-card--shadowed",
        className,
      )}
      style={style}
    >
      {(title !== undefined || extra !== undefined) ? (
        <View className="dp-card__header">
          <View className="dp-card__title">{title}</View>
          {extra !== undefined ? <View className="dp-card__extra">{extra}</View> : null}
        </View>
      ) : null}
      {children !== undefined ? (
        <View className={cn("dp-card__body", bodyClassName)} style={bodyStyle}>
          {children}
        </View>
      ) : null}
      {footer !== undefined ? <View className="dp-card__footer">{footer}</View> : null}
    </View>
  )
}