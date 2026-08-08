import * as React from "react"

import { cn } from "@workspace/ui/lib/utils"

function Input({ className, type, ...props }: React.ComponentProps<"input">) {
  return (
    <input
      type={type}
      data-slot="input"
      className={cn(
        "h-(--control-h-md) w-full min-w-0 rounded-[var(--neu-radius-md)] border border-white/70 bg-white/74 px-3.5 py-2 text-sm text-foreground shadow-[inset_0_1px_0_rgba(255,255,255,0.8),0_8px_24px_rgba(15,23,42,0.04)] backdrop-blur-xl transition-[background,border-color,box-shadow,color,transform] duration-200 placeholder:text-muted-foreground hover:bg-white/88 hover:shadow-[inset_0_1px_0_rgba(255,255,255,0.84),0_12px_28px_rgba(15,23,42,0.06)] focus-visible:border-ring/50 focus-visible:ring-4 focus-visible:ring-ring/40 outline-none file:inline-flex file:h-6 file:border-0 file:bg-transparent file:text-sm file:font-medium file:text-foreground disabled:pointer-events-none disabled:cursor-not-allowed disabled:opacity-45 dark:border-white/10 dark:bg-white/6 dark:hover:bg-white/8 dark:shadow-[inset_0_1px_0_rgba(255,255,255,0.06),0_10px_26px_rgba(0,0,0,0.28)] aria-invalid:border-destructive/40 aria-invalid:ring-4 aria-invalid:ring-destructive/15",
        className
      )}
      {...props}
    />
  )
}

export { Input }
