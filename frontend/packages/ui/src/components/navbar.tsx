"use client";

import * as React from "react";
import { cva, type VariantProps } from "class-variance-authority";
import type { LucideIcon } from "lucide-react";
import { MoreHorizontal } from "lucide-react";

import { Button } from "@workspace/ui/components/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@workspace/ui/components/dropdown-menu";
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

// 导航项容器内各项之间的间距（对应 tailwind gap-1 = 0.25rem = 4px）
const ITEM_GAP = 4;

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
  /**
   * 「更多」下拉菜单中，导航项下方额外的操作项。
   * 会在导航项与其之间插入一条分隔线，用于放置登录/个人中心/退出等操作。
   */
  moreActions?: React.ReactNode;
  className?: string;
}

function NavBar({
  items,
  activeId,
  defaultActiveId,
  onNavigate,
  brand,
  actions,
  moreActions,
  variant = "default",
  className,
}: NavBarProps) {
  const [internalActive, setInternalActive] = React.useState(defaultActiveId);
  const isControlled = activeId !== undefined;
  const current = isControlled ? activeId : internalActive;

  const itemsContainerRef = React.useRef<HTMLDivElement>(null);
  const itemRefs = React.useRef<Map<string, HTMLDivElement>>(new Map());
  const [visibleIds, setVisibleIds] = React.useState<string[]>(
    items.map((item) => item.id),
  );
  const [overflowIds, setOverflowIds] = React.useState<string[]>([]);

  const handleClick = (id: string) => {
    if (!isControlled) setInternalActive(id);
    onNavigate?.(id);
  };

  /**
   * 根据容器当前宽度，计算哪些导航项可以直接显示，哪些需要移入「更多」下拉菜单。
   */
  const recalcOverflow = React.useCallback(() => {
    const container = itemsContainerRef.current;
    if (!container || items.length === 0) {
      setVisibleIds(items.map((item) => item.id));
      setOverflowIds([]);
      return;
    }

    const containerWidth = container.getBoundingClientRect().width;
    const visible: string[] = [];
    const overflow: string[] = [];
    let used = 0;

    for (const item of items) {
      const el = itemRefs.current.get(item.id);
      const itemWidth = el ? el.offsetWidth : 0;
      const needed =
        visible.length === 0
          ? itemWidth
          : used + ITEM_GAP + itemWidth;

      if (needed <= containerWidth) {
        visible.push(item.id);
        used = needed;
      } else {
        overflow.push(item.id);
      }
    }

    setVisibleIds(visible);
    setOverflowIds(overflow);
  }, [items]);

  // 容器尺寸或各项宽度变化时重新计算折叠。
  // items 变化（如登录状态导致可见项增减）时重新观察新的项元素，避免遗漏。
  React.useEffect(() => {
    const container = itemsContainerRef.current;
    if (!container) return;

    const observer = new ResizeObserver(() => {
      recalcOverflow();
    });
    observer.observe(container);
    itemRefs.current.forEach((el) => observer.observe(el));

    return () => {
      observer.disconnect();
    };
  }, [recalcOverflow, items]);

  // items 或每项 DOM 就绪后进行首次计算
  React.useEffect(() => {
    recalcOverflow();
  }, [recalcOverflow]);

  const renderItem = (item: NavBarItem, isOverflow: boolean) => {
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
      onClick: (
        event: React.MouseEvent<HTMLAnchorElement | HTMLButtonElement>,
      ) => {
        if (onNavigate) event.preventDefault();
        handleClick(item.id);
      },
    };

    const itemElement = item.href ? (
      <a key={item.id} href={item.href} className={itemClassName} {...sharedProps}>
        {content}
      </a>
    ) : (
      <Button
        key={item.id}
        type="button"
        variant="ghost"
        size="sm"
        className={itemClassName}
        {...sharedProps}
      >
        {content}
      </Button>
    );

    if (isOverflow) {
      return itemElement;
    }

    return (
      <div
        key={item.id}
        ref={(el: HTMLDivElement | null) => {
          if (el) itemRefs.current.set(item.id, el);
        }}
        className="shrink-0"
      >
        {itemElement}
      </div>
    );
  };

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
        className="flex flex-1 items-center gap-1"
      >
        {visibleIds.map((id) => {
          const item = items.find((i) => i.id === id);
          return item ? renderItem(item, false) : null;
        })}
        {overflowIds.length > 0 ? (
          <DropdownMenu>
            <DropdownMenuTrigger asChild>
              <Button
                variant="ghost"
                size="sm"
                className={cn(
                  navbarItemVariants({ active: false }),
                  "shrink-0",
                  "data-[state=open]:bg-accent data-[state=open]:text-accent-foreground",
                )}
                aria-label="更多导航"
              >
                <MoreHorizontal className="size-4 shrink-0" />
              </Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end" className="w-72 min-w-72">
              {overflowIds.map((id) => {
                const item = items.find((i) => i.id === id);
                if (!item) return null;
                return renderItem(item, true);
              })}
              {moreActions ? (
                <>
                  <DropdownMenuSeparator />
                  {moreActions}
                </>
              ) : null}
            </DropdownMenuContent>
          </DropdownMenu>
        ) : null}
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
