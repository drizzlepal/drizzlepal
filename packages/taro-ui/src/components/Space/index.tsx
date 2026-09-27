import { View } from "@tarojs/components"
import { Children, type ReactNode, isValidElement } from "react"
import type { CSSProperties } from "react"
import { cn } from "../../lib/cn"
import "./index.scss"

export type SpaceDirection = "horizontal" | "vertical"
export type SpaceAlign = "start" | "center" | "end" | "baseline"

export interface SpaceProps {
  direction?: SpaceDirection
  size?: number
  align?: SpaceAlign
  wrap?: boolean
  className?: string
  style?: CSSProperties | string
  children?: ReactNode
}

export function Space({
  direction = "horizontal",
  size = 16,
  align = "start",
  wrap = false,
  className,
  style,
  children,
}: SpaceProps) {
  const items = Children.toArray(children).filter(isValidElement)

  return (
    <View
      className={cn(
        "dp-space",
        `dp-space--${direction}`,
        `dp-space--align-${align}`,
        wrap && "dp-space--wrap",
        className,
      )}
      style={style}
    >
      {items.map((child, index) => {
        const withGap = index < items.length - 1
        const gapStyle: CSSProperties =
          direction === "horizontal"
            ? { marginRight: withGap ? size : undefined }
            : { marginBottom: withGap ? size : undefined }
        return (
          <View
            key={index}
            className="dp-space__item"
            style={index === 0 ? undefined : gapStyle}
          >
            {child}
          </View>
        )
      })}
    </View>
  )
}