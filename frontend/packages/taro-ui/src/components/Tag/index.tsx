import { View, Text } from "@tarojs/components"
import type { CSSProperties, ReactNode } from "react"
import { cn } from "../../lib/cn"
import "./index.scss"

export type TagType = "default" | "primary" | "success" | "warning" | "danger"

export interface TagProps {
  type?: TagType
  size?: "sm" | "md"
  outlined?: boolean
  closable?: boolean
  round?: boolean
  className?: string
  style?: CSSProperties | string
  children?: ReactNode
  onClose?: () => void
}

export function Tag({
  type = "default",
  size = "md",
  outlined = false,
  closable = false,
  round = false,
  className,
  style,
  children,
  onClose,
}: TagProps) {
  return (
    <View
      className={cn(
        "dp-tag",
        `dp-tag--${type}`,
        `dp-tag--${size}`,
        outlined && "dp-tag--outlined",
        round && "dp-tag--round",
        className,
      )}
      style={style}
    >
      <Text className="dp-tag__content">{children}</Text>
      {closable ? (
        <View
          className="dp-tag__close"
          hoverClass="dp-tag__close--hover"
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