"use client";

import * as React from "react";
import { X } from "lucide-react";

import {
  Drawer,
  DrawerContent,
  DrawerDescription,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";
import { Button } from "@workspace/ui/components/button";

import { NotificationsPageClient } from "@/app/(dashboard)/settings/notifications/notifications-page-client";

interface NotificationPrefsDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

/** 通知偏好抽屉：在个人中心内弹出通知开关设置，不跳转页面。 */
export function NotificationPrefsDrawer({
  open,
  onOpenChange,
}: NotificationPrefsDrawerProps) {
  return (
    <Drawer
      open={open}
      onOpenChange={onOpenChange}
      direction="right"
      dismissible={false}
    >
      <DrawerContent className="w-full max-w-[80rem] p-0">
        <DrawerHeader className="sr-only">
          <DrawerTitle>通知偏好</DrawerTitle>
          <DrawerDescription>按类型开关推送</DrawerDescription>
        </DrawerHeader>
        {/* dismissible=false 时 vaul 会拦截内部 setOpen，关闭必须走受控 onOpenChange */}
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label="关闭通知偏好"
          className="absolute top-3 right-3 z-10"
          onClick={() => onOpenChange(false)}
        >
          <X className="size-4" />
        </Button>
        <NotificationsPageClient />
      </DrawerContent>
    </Drawer>
  );
}
