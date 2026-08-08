import * as React from "react";
import { cva, type VariantProps } from "class-variance-authority";
import { Slot } from "radix-ui";

import { cn } from "@workspace/ui/lib/utils";

const buttonVariants = cva(
  "inline-flex shrink-0 cursor-pointer items-center justify-center whitespace-nowrap rounded-full border border-transparent bg-clip-padding text-[0.8125rem] font-medium tracking-[-0.01em] text-foreground outline-none transition-[background,color,border-color,box-shadow,transform,opacity] duration-200 ease-out select-none focus-visible:border-ring/40 focus-visible:ring-4 focus-visible:ring-ring/45 aria-invalid:border-destructive/40 aria-invalid:ring-4 aria-invalid:ring-destructive/15 disabled:pointer-events-none disabled:opacity-45 [&_svg:not([class*='size-'])]:size-4 [&_svg]:pointer-events-none [&_svg]:shrink-0 hover:-translate-y-[0.0625rem] active:translate-y-0 active:scale-[0.985]",
  {
    variants: {
      variant: {
        default: "bg-[linear-gradient(180deg,rgba(0,113,227,0.96),rgba(0,95,191,0.96))] text-primary-foreground shadow-[0_0.625rem_1.75rem_rgba(0,113,227,0.24)] hover:shadow-[0_1rem_2.125rem_rgba(0,113,227,0.3)]",
        outline:
          "border-white/70 bg-white/72 text-foreground shadow-[0_0.75rem_1.875rem_rgba(15,23,42,0.06)] backdrop-blur-xl hover:bg-white/88 dark:border-white/12 dark:bg-white/6 dark:hover:bg-white/10 aria-expanded:bg-white/88 dark:aria-expanded:bg-white/10",
        secondary:
          "border-white/50 bg-white/42 text-secondary-foreground shadow-[0_0.5rem_1.5rem_rgba(15,23,42,0.05)] backdrop-blur-lg hover:bg-white/62 dark:border-white/10 dark:bg-white/8 dark:hover:bg-white/12",
        ghost:
          "text-foreground/72 shadow-none hover:bg-white/58 dark:hover:bg-white/8 hover:text-foreground",
        destructive:
          "border-transparent bg-[linear-gradient(180deg,rgba(255,69,58,0.96),rgba(224,53,44,0.96))] text-white shadow-[0_0.625rem_1.5rem_rgba(255,69,58,0.22)] hover:shadow-[0_1rem_2rem_rgba(255,69,58,0.28)]",
        link: "text-primary underline-offset-4 hover:underline",
        neumorphic:
          "border-[var(--neu-border)] bg-[var(--neu-white)] text-[var(--text)] shadow-[var(--shadow-drop),var(--shadow-inner)] backdrop-blur-xl hover:shadow-[var(--shadow-raise)] active:shadow-[var(--shadow-press)]",
        "neumorphic-primary":
          "border-transparent bg-[linear-gradient(180deg,rgba(0,113,227,0.16),rgba(0,113,227,0.06))] text-[var(--text)] shadow-[var(--shadow-drop),var(--shadow-inner)] backdrop-blur-xl hover:shadow-[var(--shadow-raise)] active:shadow-[var(--shadow-press)]",
      },
      size: {
        default:
          "h-(--control-h-md) gap-1.5 px-4 has-data-[icon=inline-end]:pr-3 has-data-[icon=inline-start]:pl-3",
        xs: "h-(--control-h-xs) gap-1 rounded-full px-2.5 text-[0.6875rem] has-data-[icon=inline-end]:pr-2 has-data-[icon=inline-start]:pl-2 [&_svg:not([class*='size-'])]:size-3",
        sm: "h-(--control-h-sm) gap-1.5 rounded-full px-3 text-xs has-data-[icon=inline-end]:pr-2.5 has-data-[icon=inline-start]:pl-2.5 [&_svg:not([class*='size-'])]:size-3.5",
        lg: "h-(--control-h-lg) gap-2 px-5 text-sm has-data-[icon=inline-end]:pr-4 has-data-[icon=inline-start]:pl-4",
        icon: "size-(--control-h-md)",
        "icon-xs":
          "size-(--control-h-xs) rounded-full [&_svg:not([class*='size-'])]:size-3",
        "icon-sm":
          "size-(--control-h-sm) rounded-full",
        "icon-lg": "size-(--control-h-lg) rounded-full",
      },
    },
    defaultVariants: {
      variant: "default",
      size: "default",
    },
  },
);

function Button({
  className,
  variant = "default",
  size = "default",
  asChild = false,
  ...props
}: React.ComponentProps<"button"> &
  VariantProps<typeof buttonVariants> & {
    asChild?: boolean;
  }) {
  const Comp = asChild ? Slot.Root : "button";

  return (
    <Comp
      data-slot="button"
      data-variant={variant}
      data-size={size}
      className={cn(buttonVariants({ variant, size, className }))}
      {...props}
    />
  );
}

export { Button, buttonVariants };
