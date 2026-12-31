"use client";

import { X } from "lucide-react";

import {
  Drawer,
  DrawerContent,
  DrawerDescription,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";
import { Button } from "@workspace/ui/components/button";

import { AppearancePageClient } from "@/app/(dashboard)/settings/appearance/appearance-page-client";

interface AppearanceSettingsDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function AppearanceSettingsDrawer({
  open,
  onOpenChange,
}: AppearanceSettingsDrawerProps) {
  return (
    <Drawer open={open} onOpenChange={onOpenChange} direction="right" dismissible={false}>
      <DrawerContent className="w-full max-w-[80rem] p-0">
        <DrawerHeader className="sr-only">
          <DrawerTitle>外观设置</DrawerTitle>
          <DrawerDescription>调整主题参数并预览组件效果</DrawerDescription>
        </DrawerHeader>
        {/* dismissible=false 时 vaul 会拦截内部 setOpen，关闭必须走受控 onOpenChange */}
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label="关闭外观设置"
          className="absolute top-3 right-3 z-10"
          onClick={() => onOpenChange(false)}
        >
          <X className="size-4" />
        </Button>
        <AppearancePageClient />
      </DrawerContent>
    </Drawer>
  );
}
