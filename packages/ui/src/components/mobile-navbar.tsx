"use client";

import * as React from "react";
import { cva, type VariantProps } from "class-variance-authority";
import type { LucideIcon } from "lucide-react";

import { Button } from "@workspace/ui/components/button";
import { cn } from "@workspace/ui/lib/utils";

export interface MobileNavItem {
  id: string;
  label: string;
  icon?: LucideIcon;
  href?: string;
}

const mobileNavbarVariants = cva(
  "flex items-stretch border-t border-white/65 bg-white/68 backdrop-blur-2xl supports-[backdrop-filter]:bg-white/56 dark:border-white/10 dark:bg-white/6",
  {
    variants: {
      variant: {
        default: "",
        floating: "m-3 rounded-(--neu-radius) border border-white/70 shadow-[0_1.125rem_2.625rem_rgba(15,23,42,0.12)] dark:border-white/10 dark:shadow-[0_1.5rem_3.25rem_rgba(0,0,0,0.34)]",
      },
    },
    defaultVariants: { variant: "default" },
  },
);

const mobileNavItemVariants = cva(
  "flex flex-1 cursor-pointer flex-col items-center justify-center gap-1 py-2.5 text-[0.6875rem] font-medium tracking-[0.01em] transition-[color,transform] duration-150 active:scale-[0.98]",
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
                "flex size-(--control-h-sm) items-center justify-center rounded-full transition-colors",
                active ? "bg-primary/12 shadow-[0_0.5rem_1.125rem_rgba(0,113,227,0.18)]" : "bg-transparent",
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
          onClick: () => handleClick(item.id),
        };
        if (item.href) {
          return (
            <a key={item.id} href={item.href} className={itemClassName} {...sharedProps}>
              {content}
            </a>
          );
        }
        return (
          <Button key={item.id} type="button" variant="ghost" size="sm" className={itemClassName} {...sharedProps}>
            {content}
          </Button>
        );
      })}
    </nav>
  );
}

export { MobileNavBar, mobileNavbarVariants };
