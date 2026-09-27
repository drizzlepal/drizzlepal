import { View, Text, type CommonEvent, type ITouchEvent } from "@tarojs/components"
import { useCallback, type CSSProperties, type ReactNode } from "react"
import { cn } from "../../lib/cn"
import { Loading } from "../Loading"
import "./index.scss"

export type ButtonVariant = "primary" | "secondary" | "outline" | "ghost" | "danger" | "plain"
export type ButtonSize = "sm" | "md" | "lg"

export interface ButtonProps {
  variant?: ButtonVariant
  size?: ButtonSize
  block?: boolean
  disabled?: boolean
  loading?: boolean
  loadingText?: string
  className?: string
  style?: CSSProperties | string
  children?: ReactNode
  onTap?: (e: CommonEvent | ITouchEvent) => void
}

export function Button({
  variant = "primary",
  size = "md",
  block = false,
  disabled = false,
  loading = false,
  loadingText = "加载中",
  className,
  style,
  children,
  onTap,
}: ButtonProps) {
  const handleTap = useCallback(
    (e: CommonEvent | ITouchEvent) => {
      if (disabled || loading) return
      onTap?.(e)
    },
    [disabled, loading, onTap],
  )

  return (
    <View
      className={cn(
        "dp-btn",
        `dp-btn--${variant}`,
        `dp-btn--${size}`,
        block && "dp-btn--block",
        (disabled || loading) && "dp-btn--disabled",
        className,
      )}
      style={style}
      hoverClass="dp-btn--hover"
      hoverStartTime={20}
      hoverStayTime={80}
      onTap={handleTap}
      onClick={handleTap}
    >
      {loading ? (
        <View className="dp-btn__loading">
          <Loading size="sm" color="currentColor" />
          <Text className="dp-btn__loading-text">{loadingText}</Text>
        </View>
      ) : (children ?? null)}
    </View>
  )
}