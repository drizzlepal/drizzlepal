"use client";

import * as React from "react";
import { Search, X } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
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
 * 右侧抽屉，顶部提供前端搜索（按名称或编码即时过滤），逐行展示 { 名称 + 等宽编码 }。
 */
export function DetailListDrawer({
  open,
  onOpenChange,
  title,
  description,
  items,
  emptyText = "暂无数据。",
}: DetailListDrawerProps) {
  const [query, setQuery] = React.useState("");

  // 每次打开抽屉时重置搜索词，避免残留上一次的关键词。
  React.useEffect(() => {
    if (open) setQuery("");
  }, [open]);

  const keyword = query.trim().toLowerCase();
  const filtered = keyword
    ? items.filter(
        (item) =>
          item.name.toLowerCase().includes(keyword) ||
          item.id.toLowerCase().includes(keyword),
      )
    : items;
  return (
    <Drawer open={open} onOpenChange={onOpenChange} direction="right">
      <DrawerContent className="w-full sm:max-w-2xl">
        <DrawerHeader className="flex-row items-center justify-between gap-2 pb-2">
          <div className="space-y-1">
            <DrawerTitle>{title}</DrawerTitle>
            <DrawerDescription>
              {description}
              {items.length > 0 ? ` · 共 ${items.length} 项` : ""}
            </DrawerDescription>
          </div>
          <DrawerClose asChild>
            <Button variant="ghost" size="icon" aria-label="关闭">
              <X />
            </Button>
          </DrawerClose>
        </DrawerHeader>
        {items.length > 0 ? (
          <div className="px-5 pb-2">
            <div className="relative">
              <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="搜索名称或编码"
                className="pl-9"
                aria-label="搜索列表"
              />
              {query ? (
                <Button
                  variant="ghost"
                  size="icon"
                  className="absolute top-1/2 right-1 h-7 w-7 -translate-y-1/2"
                  aria-label="清空搜索"
                  onClick={() => setQuery("")}
                >
                  <X className="h-4 w-4" />
                </Button>
              ) : null}
            </div>
          </div>
        ) : null}
        <div className="min-h-0 flex-1 overflow-auto px-5 pb-5">
          {items.length === 0 ? (
            <p className="text-sm text-muted-foreground">{emptyText}</p>
          ) : filtered.length === 0 ? (
            <p className="text-sm text-muted-foreground">
              没有匹配「{query.trim()}」的结果。
            </p>
          ) : (
            <ul className="space-y-2">
              {filtered.map((item) => (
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
