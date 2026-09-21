import * as React from "react"

import { Eye, EyeOff } from "lucide-react"

import { cn } from "@workspace/ui/lib/utils"
import { Tooltip, TooltipContent, TooltipTrigger } from "@workspace/ui/components/tooltip"

const inputBaseClass =
  "ui-input w-full min-w-0 text-dp-md text-foreground outline-none"

function Input({ className, type, ...props }: React.ComponentProps<"input">) {
  const [visible, setVisible] = React.useState(false)

  if (type === "password-visible") {
    return (
      <div className="relative">
        <input
          type={visible ? "text" : "password"}
          data-slot="input"
          className={cn(inputBaseClass, "pr-11", className)}
          {...props}
        />
        <Tooltip>
          <TooltipTrigger asChild>
            <button
              type="button"
              data-slot="input-password-toggle"
              aria-label={visible ? "隐藏密码" : "显示密码"}
              tabIndex={-1}
              className="absolute inset-y-0 right-0 flex w-11 cursor-pointer items-center justify-center text-muted-foreground outline-none transition-colors duration-200 focus-visible:ring-2 focus-visible:ring-ring/40 hover:text-foreground"
              onClick={() => setVisible((v) => !v)}
            >
              {visible ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
            </button>
          </TooltipTrigger>
          <TooltipContent side="top">
            {visible ? "隐藏密码" : "显示密码"}
          </TooltipContent>
        </Tooltip>
      </div>
    )
  }

  return <input type={type} data-slot="input" className={cn(inputBaseClass, className)} {...props} />
}

export { Input }
