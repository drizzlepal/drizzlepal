"use client";

import * as React from "react";
import { cva, type VariantProps } from "class-variance-authority";
import type { LucideIcon } from "lucide-react";

import { cn } from "@workspace/ui/lib/utils";

export interface MobileNavItem {
  id: string;
  label: string;
  icon?: LucideIcon;
  href?: string;
}

const mobileNavbarVariants = cva(
  "flex items-stretch border-t border-border bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/80",
  {
    variants: {
      variant: {
        default: "",
        floating: "m-3 rounded-2xl border shadow-lg",
      },
    },
    defaultVariants: { variant: "default" },
  },
);

const mobileNavItemVariants = cva(
  "flex flex-1 flex-col items-center justify-center gap-1 py-2 text-[11px] font-medium transition-colors",
  {
    variants: {
      active: {
        true: "text-primary",
        false: "text-muted-foreground hover:text-foreground",
      },
    },
    defaultVariants: { active: false },
  },
);

interface MobileNavBarProps extends VariantProps<typeof mobileNavbarVariants> {
  items: MobileNavItem[];
  /** 受控模式下的当前激活项 id */
  activeId?: string;
  /** 非受控模式下的初始激活项 id */
  defaultActiveId?: string;
  /** 点击导航项时回调（收到该项 id） */
  onNavigate?: (id: string) => void;
  className?: string;
}

function MobileNavBar({
  items,
  activeId,
  defaultActiveId,
  onNavigate,
  variant = "default",
  className,
}: MobileNavBarProps) {
  const [internalActive, setInternalActive] = React.useState(defaultActiveId);
  const isControlled = activeId !== undefined;
  const current = isControlled ? activeId : internalActive;

  const handleClick = (id: string) => {
    if (!isControlled) setInternalActive(id);
    onNavigate?.(id);
  };

  return (
    <nav
      data-slot="mobile-navbar"
      className={cn(mobileNavbarVariants({ variant }), className)}
    >
      {items.map((item) => {
        const Icon = item.icon;
        const active = current === item.id;
        const content = (
          <>
            <span
              className={cn(
                "flex size-8 items-center justify-center rounded-full transition-colors",
                active ? "bg-primary/10" : "bg-transparent",
              )}
            >
              {Icon ? <Icon className="size-5 shrink-0" /> : null}
            </span>
            {item.label}
          </>
        );
        const itemClassName = cn(mobileNavItemVariants({ active }));
        const sharedProps = {
          "data-active": active || undefined,
          className: itemClassName,
          onClick: () => handleClick(item.id),
        };
        if (item.href) {
          return (
            <a key={item.id} href={item.href} {...sharedProps}>
              {content}
            </a>
          );
        }
        return (
          <button key={item.id} type="button" {...sharedProps}>
            {content}
          </button>
        );
      })}
    </nav>
  );
}

export { MobileNavBar, mobileNavbarVariants };
