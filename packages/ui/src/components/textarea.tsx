import * as React from "react"

import { cn } from "@workspace/ui/lib/utils"

function Textarea({ className, ...props }: React.ComponentProps<"textarea">) {
  return (
    <textarea
      data-slot="textarea"
      className={cn(
        "min-h-[88px] w-full rounded-[var(--neu-radius-lg)] border border-white/70 bg-white/74 px-4 py-3 text-sm text-foreground shadow-[inset_0_1px_0_rgba(255,255,255,0.8),0_10px_28px_rgba(15,23,42,0.05)] backdrop-blur-xl transition-[background,border-color,box-shadow,color,transform] duration-200 placeholder:text-muted-foreground hover:bg-white/88 hover:shadow-[inset_0_1px_0_rgba(255,255,255,0.84),0_14px_30px_rgba(15,23,42,0.07)] focus-visible:border-ring/50 focus-visible:ring-4 focus-visible:ring-ring/40 outline-none disabled:pointer-events-none disabled:cursor-not-allowed disabled:opacity-45 dark:border-white/10 dark:bg-white/6 dark:hover:bg-white/8 dark:shadow-[inset_0_1px_0_rgba(255,255,255,0.06),0_10px_28px_rgba(0,0,0,0.28)] aria-invalid:border-destructive/40 aria-invalid:ring-4 aria-invalid:ring-destructive/15",
        className
      )}
      {...props}
    />
  )
}

export { Textarea }
