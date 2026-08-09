import * as React from "react"
import { cva, type VariantProps } from "class-variance-authority"

import { cn } from "@workspace/ui/lib/utils"

const emptyStateVariants = cva(
  "flex h-full w-full flex-col items-center justify-center gap-1.5 px-6 py-12 text-center",
  {
    variants: {
      size: {
        default: "",
        sm: "px-4 py-8",
        lg: "px-8 py-16",
      },
    },
    defaultVariants: {
      size: "default",
    },
  }
)

export interface EmptyStateProps
  extends Omit<React.HTMLAttributes<HTMLDivElement>, "title">,
    VariantProps<typeof emptyStateVariants> {
  /** The icon shown above the title. */
  icon?: React.ReactNode
  /** The main title text. */
  title?: React.ReactNode
  /** Description text shown below the title. */
  description?: React.ReactNode
  /** Optional action area (buttons, links, etc.). */
  action?: React.ReactNode
}

function EmptyState({
  className,
  size,
  icon,
  title,
  description,
  action,
  children,
  ...props
}: EmptyStateProps) {
  return (
    <div data-slot="empty-state" className={cn(emptyStateVariants({ size }), className)} {...props}>
      {icon && (
        <div className="mb-1 flex size-14 items-center justify-center rounded-[var(--neu-radius-lg)] border border-white/60 bg-white/55 text-muted-foreground shadow-[inset_0_0.0625rem_0_rgba(255,255,255,0.8),0_0.5rem_1.5rem_rgba(15,23,42,0.05)] backdrop-blur-xl dark:border-white/10 dark:bg-white/6 dark:shadow-[inset_0_0.0625rem_0_rgba(255,255,255,0.06),0_0.625rem_1.625rem_rgba(0,0,0,0.28)]">
          <span className="[&>svg]:size-6 [&>svg]:stroke-[1.75]">{icon}</span>
        </div>
      )}
      {title && <p className="text-base font-semibold tracking-[-0.01em] text-foreground">{title}</p>}
      {description && (
        <p className="max-w-sm text-sm leading-6 text-muted-foreground">{description}</p>
      )}
      {action && <div className="mt-2">{action}</div>}
      {children}
    </div>
  )
}

export { EmptyState, emptyStateVariants }
