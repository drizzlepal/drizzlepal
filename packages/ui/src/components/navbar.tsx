"use client";

import * as React from "react";
import { cva, type VariantProps } from "class-variance-authority";
import type { LucideIcon } from "lucide-react";

import { Button } from "@workspace/ui/components/button";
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
      default: "ui-navbar h-16",
      floating:
        "ui-navbar ui-navbar-floating h-14",
    },
  },
  defaultVariants: { variant: "default" },
});

const navbarItemVariants = cva(
  "ui-navbar-item inline-flex shrink-0 cursor-pointer items-center gap-1.5 px-3.5 py-2 font-medium transition-[background,color,box-shadow,transform] duration-150 hover:-translate-y-[0.0625rem] active:translate-y-0 active:scale-[0.99]",
  {
    variants: {
      active: {
        true: "ui-navbar-item-active",
        false: "ui-navbar-item-inactive",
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
            onClick: (event: React.MouseEvent<HTMLAnchorElement | HTMLButtonElement>) => {
              if (onNavigate) event.preventDefault();
              handleClick(item.id);
            },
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
