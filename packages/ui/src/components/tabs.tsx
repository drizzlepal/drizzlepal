"use client";

import * as React from "react";
import { cva, type VariantProps } from "class-variance-authority";
import { Tabs as TabsPrimitive } from "radix-ui";

import { cn } from "@workspace/ui/lib/utils";

type TabsPlacement = "top-left" | "top-right" | "left-top" | "right-top";

const tabsRootVariants = cva(
  "ui-tab-root group/tabs min-h-0 gap-2 p-1.5",
  {
  variants: {
    placement: {
      "top-left": "flex flex-col items-start",
      "top-right": "flex flex-col items-end",
      "left-top": "flex flex-row items-start",
      "right-top": "flex flex-row-reverse items-start",
    },
  },
  defaultVariants: {
    placement: "top-left",
  },
});

function Tabs({
  className,
  placement = "top-left",
  ...props
}: React.ComponentProps<typeof TabsPrimitive.Root> & { placement?: TabsPlacement }) {
  const orientation = placement === "left-top" || placement === "right-top" ? "vertical" : "horizontal";

  return (
    <TabsPrimitive.Root
      data-slot="tabs"
      data-orientation={orientation}
      data-placement={placement}
      className={cn(
        tabsRootVariants({ placement }),
        className,
      )}
      {...props}
    />
  );
}

const tabsListVariants = cva(
  "group/tabs-list inline-flex w-fit items-center justify-center text-muted-foreground group-data-vertical/tabs:h-fit group-data-vertical/tabs:flex-col group-data-horizontal/tabs:min-h-(--control-h-md) rounded-dp-pill border border-transparent bg-transparent p-1",
  {
    variants: {
      variant: {
        default: "",
        line: "gap-1 bg-transparent",
      },
    },
    defaultVariants: {
      variant: "default",
    },
  },
);

function TabsList({
  className,
  variant = "default",
  ...props
}: React.ComponentProps<typeof TabsPrimitive.List> &
  VariantProps<typeof tabsListVariants>) {
  return (
    <TabsPrimitive.List
      data-slot="tabs-list"
      data-variant={variant}
      className={cn(tabsListVariants({ variant }), className)}
      {...props}
    />
  );
}

function TabsTrigger({
  className,
  ...props
}: React.ComponentProps<typeof TabsPrimitive.Trigger>) {
  return (
    <TabsPrimitive.Trigger
      data-slot="tabs-trigger"
        className={cn(
          "ui-tab-trigger relative inline-flex h-[calc(100%-0.125rem)] flex-1 cursor-pointer items-center justify-center whitespace-nowrap border border-transparent px-3 py-1 font-medium text-foreground/58 transition-all duration-200 group-data-vertical/tabs:w-full group-data-vertical/tabs:justify-start gap-1.5 active:translate-y-0 active:scale-[0.99] [&_svg:not([class*='size-'])]:size-4 [&_svg]:pointer-events-none [&_svg]:shrink-0 disabled:pointer-events-none disabled:opacity-50 focus-visible:border-ring/40 focus-visible:ring-4 focus-visible:ring-ring/30",
          "group-data-[variant=line]/tabs-list:bg-transparent group-data-[variant=line]/tabs-list:data-[state=active]:bg-primary/10 dark:group-data-[variant=line]/tabs-list:data-[state=active]:bg-primary/18",
          "data-[state=active]:ui-tab-trigger-active",
          "data-[state=active]:before:absolute data-[state=active]:before:inset-x-3 data-[state=active]:before:bottom-1 data-[state=active]:before:h-[0.0625rem] data-[state=active]:before:rounded-dp-pill data-[state=active]:before:bg-(--dp-tabs-underline) group-data-[variant=line]/tabs-list:data-[state=active]:before:hidden",
          className,
        )}
      {...props}
    />
  );
}

function TabsContent({
  className,
  ...props
}: React.ComponentProps<typeof TabsPrimitive.Content>) {
  return (
    <TabsPrimitive.Content
      data-slot="tabs-content"
      className={cn(
        "text-sm min-h-0 flex-1 bg-transparent p-0 outline-none",
        className,
      )}
      {...props}
    />
  );
}

export { Tabs, TabsList, TabsTrigger, TabsContent, tabsListVariants };
