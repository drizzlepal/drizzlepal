"use client";

import { X } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import {
  Drawer,
  DrawerClose,
  DrawerContent,
  DrawerDescription,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";

export interface DetailListItem {
  id: string;
  name: string;
}

interface DetailListDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  title: string;
  description: string;
  items: DetailListItem[];
  emptyText?: string;
}

/**
 * 详情列表抽屉：表格行内「点击查看详情」的统一展示层。
 * 右侧抽屉，逐行展示 { 名称 + 等宽编码 }。
 */
export function DetailListDrawer({
  open,
  onOpenChange,
  title,
  description,
  items,
  emptyText = "暂无数据。",
}: DetailListDrawerProps) {
  return (
    <Drawer open={open} onOpenChange={onOpenChange} direction="right">
      <DrawerContent className="w-full sm:max-w-2xl">
        <DrawerHeader className="flex-row items-center justify-between gap-2">
          <div className="space-y-1">
            <DrawerTitle>{title}</DrawerTitle>
            <DrawerDescription>{description}</DrawerDescription>
          </div>
          <DrawerClose asChild>
            <Button variant="ghost" size="icon" aria-label="关闭">
              <X />
            </Button>
          </DrawerClose>
        </DrawerHeader>
        <div className="min-h-0 flex-1 overflow-auto px-5 pb-5">
          {items.length === 0 ? (
            <p className="text-sm text-muted-foreground">{emptyText}</p>
          ) : (
            <ul className="space-y-2">
              {items.map((item) => (
                <li
                  key={item.id}
                  className="flex items-center justify-between gap-3 rounded-xl border border-border/60 bg-background/70 px-3 py-2"
                >
                  <span className="text-sm font-medium">{item.name}</span>
                  <span className="font-mono text-xs text-muted-foreground">
                    {item.id}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </div>
      </DrawerContent>
    </Drawer>
  );
}
