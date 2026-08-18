"use client";

import {
  Drawer,
  DrawerContent,
  DrawerDescription,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";

import { AuthSettingsClient } from "@/app/(dashboard)/auth/settings/settings-client";
import type { EffectiveSettingResponse, SettingResponse } from "@/lib/settings-api";

interface SystemSettingsDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  initialKey?: string;
  userSetting: SettingResponse | null;
  systemSetting: SettingResponse | null;
  effectiveSetting: EffectiveSettingResponse | null;
}

export function SystemSettingsDrawer({
  open,
  onOpenChange,
  initialKey = "dashboard.layout",
  userSetting,
  systemSetting,
  effectiveSetting,
}: SystemSettingsDrawerProps) {
  return (
    <Drawer open={open} onOpenChange={onOpenChange} direction="right">
      <DrawerContent className="w-full max-w-[72rem] p-0">
        <DrawerHeader className="sr-only">
          <DrawerTitle>系统设置</DrawerTitle>
          <DrawerDescription>按键读取并维护用户设置、系统设置与当前生效配置</DrawerDescription>
        </DrawerHeader>
        <AuthSettingsClient
          initialKey={initialKey}
          userSetting={userSetting}
          systemSetting={systemSetting}
          effectiveSetting={effectiveSetting}
        />
      </DrawerContent>
    </Drawer>
  );
}
