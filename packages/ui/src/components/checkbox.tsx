"use client";

import * as React from "react";
import { Checkbox as CheckboxPrimitive } from "radix-ui";

import { cn } from "@workspace/ui/lib/utils";
import { CheckIcon, MinusIcon } from "lucide-react";

function Checkbox({
  className,
  checked,
  indeterminate,
  ...props
}: React.ComponentProps<typeof CheckboxPrimitive.Root> & {
  /** Indeterminate state */
  indeterminate?: boolean;
}) {
  const isIndeterminate = indeterminate === true;

  return (
    <CheckboxPrimitive.Root
      data-slot="checkbox"
      checked={isIndeterminate ? true : checked}
      className={cn(
        "peer relative flex size-5 shrink-0 cursor-pointer items-center justify-center rounded-[var(--neu-radius-xs)] border border-white/70 bg-white/72 text-primary shadow-[inset_0_1px_0_rgba(255,255,255,0.78),0_6px_18px_rgba(15,23,42,0.05)] backdrop-blur-xl outline-none transition-[background,border-color,box-shadow,transform] duration-150 hover:border-primary/25 hover:shadow-[inset_0_1px_0_rgba(255,255,255,0.82),0_10px_22px_rgba(15,23,42,0.07)] active:scale-[0.96] group-has-disabled/field:opacity-50 after:absolute after:-inset-x-3 after:-inset-y-2 focus-visible:border-ring/40 focus-visible:ring-4 focus-visible:ring-ring/35 data-checked:border-primary/18 data-checked:bg-primary data-checked:text-primary-foreground disabled:cursor-not-allowed disabled:opacity-45 dark:border-white/10 dark:bg-white/6 dark:hover:border-primary/30 dark:hover:bg-white/8 dark:shadow-[inset_0_1px_0_rgba(255,255,255,0.06),0_6px_18px_rgba(0,0,0,0.28)] aria-invalid:border-destructive/40 aria-invalid:ring-4 aria-invalid:ring-destructive/15",
        className,
      )}
      {...props}
    >
      <CheckboxPrimitive.Indicator
        data-slot="checkbox-indicator"
        className="grid place-content-center text-current transition-none [&>svg]:size-3.5"
      >
        {isIndeterminate ? (
          <MinusIcon className="size-3" />
        ) : (
          <CheckIcon className="size-3" />
        )}
      </CheckboxPrimitive.Indicator>
    </CheckboxPrimitive.Root>
  );
}

export { Checkbox };
