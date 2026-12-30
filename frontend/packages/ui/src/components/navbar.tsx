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
  /** 导航项溢出出顶部条时回调，收到被收起的项 id 列表（从右往左）。不传则保持原有 overflow-x-auto 行为。 */
  onOverflowChange?: (overflowedIds: string[]) => void;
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
  onOverflowChange,
}: NavBarProps) {
  const [internalActive, setInternalActive] = React.useState(defaultActiveId);
  const isControlled = activeId !== undefined;
  const current = isControlled ? activeId : internalActive;
  const itemsContainerRef = React.useRef<HTMLDivElement>(null);
  const [overflowedIds, setOverflowedIds] = React.useState<string[]>([]);
  // 缓存每个导航项的测量宽度，display: none 的项无法通过 getBoundingClientRect 获取真实宽度
  const itemWidthsRef = React.useRef<Map<string, number>>(new Map());

  const handleClick = (id: string) => {
    if (!isControlled) setInternalActive(id);
    onNavigate?.(id);
  };

  /**
   * 从右往左累加各导航项宽度，超出容器可用宽度的项标记为溢出。
   * 缓存宽度用于处理 display: none 的项。
   */
  const computeOverflowedIds = React.useCallback((): string[] => {
    const container = itemsContainerRef.current;
    if (!container) return [];

    const children = Array.from(container.children);
    const containerWidth = container.clientWidth;

    const widths: number[] = [];
    children.forEach((child) => {
      const el = child as HTMLElement;
      const id = el.dataset?.navbarItemId ?? "";
      const rect = el.getBoundingClientRect();
      let width = rect.width;
      if (width === 0 && id) {
        width = itemWidthsRef.current.get(id) ?? 0;
      } else if (id) {
        itemWidthsRef.current.set(id, width);
      }
      widths.push(width);
    });

    const overflowed: string[] = [];
    let remaining = containerWidth;
    // 从右往左：最右边的项最先被收起
    for (let i = children.length - 1; i >= 0; i--) {
      const el = children[i] as HTMLElement;
      const id = el.dataset?.navbarItemId ?? "";
      const w = widths[i] ?? 0;
      if (w === 0) continue;
      if (remaining < w) {
        overflowed.unshift(id);
      } else {
        remaining -= w;
        if (i > 0) remaining -= 4; // 容器 gap-1 = 4px
      }
    }
    return overflowed;
  }, []);

  const adjustOverflow = React.useCallback(() => {
    const next = computeOverflowedIds();
    const changed = JSON.stringify(next) !== JSON.stringify(overflowedIds);
    if (changed) {
      setOverflowedIds(next);
      onOverflowChange?.(next);
    }
  }, [computeOverflowedIds, overflowedIds, onOverflowChange]);

  // 首次挂载后测量并收起溢出项（useLayoutEffect 在浏览器绘制前同步执行，无闪烁）
  React.useLayoutEffect(() => {
    adjustOverflow();
  }, [adjustOverflow, items.length]);

  // 窗口缩放或容器尺寸变化时重新计算
  React.useEffect(() => {
    const ro = new ResizeObserver(adjustOverflow);
    if (itemsContainerRef.current) ro.observe(itemsContainerRef.current);
    return () => ro.disconnect();
  }, [adjustOverflow]);

  return (
    <nav data-slot="navbar" className={cn(navbarVariants({ variant }), className)}>
      {brand ? (
        <div data-slot="navbar-brand" className="flex shrink-0 items-center gap-2">
          {brand}
        </div>
      ) : null}
      <div
        ref={itemsContainerRef}
        data-slot="navbar-items"
        className="flex flex-1 items-center gap-1 overflow-x-auto"
      >
        {items.map((item) => {
          const Icon = item.icon;
          const active = current === item.id;
          const isOverflowed = overflowedIds.includes(item.id);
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
              <a
                key={item.id}
                href={item.href}
                className={itemClassName}
                data-navbar-item-id={item.id}
                style={{ display: isOverflowed ? "none" : undefined }}
                {...sharedProps}
              >
                {content}
              </a>
            );
          }
          return (
            <Button
              key={item.id}
              type="button"
              variant="ghost"
              size="sm"
              className={itemClassName}
              data-navbar-item-id={item.id}
              style={{ display: isOverflowed ? "none" : undefined }}
              {...sharedProps}
            >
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
