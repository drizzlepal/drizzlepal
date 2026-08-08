import * as React from "react"
import { cva, type VariantProps } from "class-variance-authority"
import { Slot } from "radix-ui"

import { cn } from "@workspace/ui/lib/utils"

const badgeVariants = cva(
  "inline-flex h-(--control-h-xs) w-fit shrink-0 items-center justify-center overflow-hidden rounded-full border px-2.5 text-[0.6875rem] font-semibold tracking-[0.01em] whitespace-nowrap transition-[background,color,border-color,box-shadow] has-data-[icon=inline-end]:pr-2 has-data-[icon=inline-start]:pl-2 [&>svg]:size-3! [&>svg]:pointer-events-none focus-visible:border-ring/40 focus-visible:ring-4 focus-visible:ring-ring/30 aria-invalid:border-destructive/40 group/badge",
  {
    variants: {
      variant: {
        default: "border-primary/35 bg-primary/14 text-primary",
        secondary: "border-white/55 bg-white/66 text-secondary-foreground dark:border-white/20 dark:bg-white/10",
        destructive: "border-destructive/35 bg-destructive/14 text-destructive",
        outline: "border-white/60 bg-white/45 text-foreground dark:border-white/20 dark:bg-white/6",
        ghost: "border-transparent bg-transparent text-muted-foreground hover:bg-white/54 hover:text-foreground dark:hover:bg-white/8",
        link: "text-primary underline-offset-4 hover:underline",
      },
    },
    defaultVariants: {
      variant: "default",
    },
  }
)

function Badge({
  className,
  variant = "default",
  asChild = false,
  ...props
}: React.ComponentProps<"span"> &
  VariantProps<typeof badgeVariants> & { asChild?: boolean }) {
  const Comp = asChild ? Slot.Root : "span"

  return (
    <Comp
      data-slot="badge"
      data-variant={variant}
      className={cn(badgeVariants({ variant }), className)}
      {...props}
    />
  )
}

export { Badge, badgeVariants }
