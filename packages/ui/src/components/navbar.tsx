"use client";

import * as React from "react";
import { cva, type VariantProps } from "class-variance-authority";
import type { LucideIcon } from "lucide-react";

import { cn } from "@workspace/ui/lib/utils";

export interface NavBarItem {
  id: string;
  label: string;
  icon?: LucideIcon;
  href?: string;
}

const navbarVariants = cva("flex items-center gap-4 px-4", {
  variants: {
    variant: {
      default: "h-14 border-b border-border bg-background",
      floating:
        "h-12 rounded-full border border-border bg-background/80 shadow-sm backdrop-blur",
    },
  },
  defaultVariants: { variant: "default" },
});

const navbarItemVariants = cva(
  "inline-flex shrink-0 items-center gap-1.5 rounded-md px-3 py-1.5 text-sm font-medium transition-colors",
  {
    variants: {
      active: {
        true: "bg-muted text-foreground",
        false: "text-muted-foreground hover:bg-muted/60 hover:text-foreground",
      },
    },
    defaultVariants: { active: false },
  },
);

interface NavBarProps extends VariantProps<typeof navbarVariants> {
  items: NavBarItem[];
  /** 受控模式下的当前激活项 id */
  activeId?: string;
  /** 非受控模式下的初始激活项 id */
  defaultActiveId?: string;
  /** 点击导航项时回调（收到该项 id） */
  onNavigate?: (id: string) => void;
  /** 左侧品牌/Logo 区域 */
  brand?: React.ReactNode;
  /** 右侧操作区（主题切换、用户菜单等） */
  actions?: React.ReactNode;
  className?: string;
}

function NavBar({
  items,
  activeId,
  defaultActiveId,
  onNavigate,
  brand,
  actions,
  variant = "default",
  className,
}: NavBarProps) {
  const [internalActive, setInternalActive] = React.useState(defaultActiveId);
  const isControlled = activeId !== undefined;
  const current = isControlled ? activeId : internalActive;

  const handleClick = (id: string) => {
    if (!isControlled) setInternalActive(id);
    onNavigate?.(id);
  };

  return (
    <nav data-slot="navbar" className={cn(navbarVariants({ variant }), className)}>
      {brand ? (
        <div data-slot="navbar-brand" className="flex shrink-0 items-center gap-2">
          {brand}
        </div>
      ) : null}
      <div
        data-slot="navbar-items"
        className="flex flex-1 items-center gap-1 overflow-x-auto"
      >
        {items.map((item) => {
          const Icon = item.icon;
          const active = current === item.id;
          const content = (
            <>
              {Icon ? <Icon className="size-4 shrink-0" /> : null}
              {item.label}
            </>
          );
          const itemClassName = cn(navbarItemVariants({ active }));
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
      </div>
      {actions ? (
        <div data-slot="navbar-actions" className="flex shrink-0 items-center gap-2">
          {actions}
        </div>
      ) : null}
    </nav>
  );
}

export { NavBar, navbarVariants };
