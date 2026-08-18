"use client";

import {
  Drawer,
  DrawerContent,
  DrawerDescription,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";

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
    <Drawer open={open} onOpenChange={onOpenChange} direction="right">
      <DrawerContent className="w-full max-w-[72rem] p-0">
        <DrawerHeader className="sr-only">
          <DrawerTitle>外观设置</DrawerTitle>
          <DrawerDescription>调整主题参数并预览组件效果</DrawerDescription>
        </DrawerHeader>
        <AppearancePageClient />
      </DrawerContent>
    </Drawer>
  );
}
