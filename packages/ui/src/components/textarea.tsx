import * as React from "react"

import { cn } from "@workspace/ui/lib/utils"

function Textarea({ className, ...props }: React.ComponentProps<"textarea">) {
  return (
    <textarea
      data-slot="textarea"
      className={cn(
        "ui-textarea w-full text-dp-md text-foreground outline-none",
        className
      )}
      {...props}
    />
  )
}

export { Textarea }
