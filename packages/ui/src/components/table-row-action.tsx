import * as React from "react";
import { Button } from "@workspace/ui/components/button";
import {
  Tooltip,
  TooltipContent,
  TooltipTrigger,
} from "@workspace/ui/components/tooltip";
import { cn } from "@workspace/ui/lib/utils";

export interface TableRowActionProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  /**
   * Icon component to display
   */
  icon: React.ReactNode;
  /**
   * Display text for the action
   */
  label: string;
  /**
   * Tooltip content to show on hover
   */
  tooltip?: React.ReactNode;
  /**
   * Position of the tooltip (default: "top")
   */
  tooltipSide?: "top" | "bottom" | "left" | "right";
  /**
   * Offset of the tooltip from the trigger (default: 4)
   */
  tooltipSideOffset?: number;
}

export function TableRowAction({
  className,
  icon,
  label,
  tooltip,
  tooltipSide = "top",
  tooltipSideOffset = 4,
  ...props
}: TableRowActionProps) {
  const button = (
    <Button
      variant="ghost"
      size="sm"
      className={cn(
        "h-(--control-h-sm) w-(--control-h-sm) p-0 hover:bg-accent/80 hover:shadow-(--dp-shadow-control) [&_svg:not([class*='size-'])]:size-4 [&_svg]:shrink-0",
        className,
      )}
      aria-label={label}
      {...props}
    >
      {icon}
    </Button>
  );

  if (!tooltip) {
    return button;
  }

  return (
    <Tooltip>
      <TooltipTrigger asChild>{button}</TooltipTrigger>
      <TooltipContent side={tooltipSide} sideOffset={tooltipSideOffset}>
        {tooltip}
      </TooltipContent>
    </Tooltip>
  );
}
