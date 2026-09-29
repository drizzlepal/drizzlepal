import * as React from "react"

import { Eye, EyeOff } from "lucide-react"

import { cn } from "@workspace/ui/lib/utils"
import { Tooltip, TooltipContent, TooltipTrigger } from "@workspace/ui/components/tooltip"

const inputBaseClass =
  "ui-input w-full min-w-0 px-3.5 py-2 text-dp-md text-foreground outline-none"

// 图标轨道：绝对定位 + w-9 居中，与输入框 ps-9/pe-9 一一对应，文字不会压到图标
const iconTrackClass =
  "pointer-events-none absolute inset-y-0 flex w-9 items-center justify-center text-muted-foreground [&_svg]:size-4"

export interface InputProps extends React.ComponentProps<"input"> {
  /** 输入框起始侧（左）内嵌图标，与文字自动避让，无需手写绝对定位包装 */
  startIcon?: React.ReactNode
  /** 输入框结束侧（右）内嵌图标 */
  endIcon?: React.ReactNode
}

function Input({ className, type, startIcon, endIcon, ...props }: InputProps) {
  const [visible, setVisible] = React.useState(false)
  const hasStartIcon = Boolean(startIcon)

  if (type === "password-visible") {
    return (
      <div className="relative w-full">
        {hasStartIcon && (
          <span aria-hidden className={cn(iconTrackClass, "left-0")}>{startIcon}</span>
        )}
        <input
          type={visible ? "text" : "password"}
          data-slot="input"
          className={cn(inputBaseClass, hasStartIcon && "ps-9", "pe-11", className)}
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

  if (!hasStartIcon && !endIcon) {
    return <input type={type} data-slot="input" className={cn(inputBaseClass, className)} {...props} />
  }

  return (
    <div className="relative w-full">
      {hasStartIcon && (
        <span aria-hidden className={cn(iconTrackClass, "left-0")}>{startIcon}</span>
      )}
      <input
        type={type}
        data-slot="input"
        className={cn(inputBaseClass, hasStartIcon && "ps-9", endIcon && "pe-9", className)}
        {...props}
      />
      {endIcon && (
        <span aria-hidden className={cn(iconTrackClass, "right-0")}>{endIcon}</span>
      )}
    </div>
  )
}

export { Input }
