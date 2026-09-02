"use client";

import * as React from "react";
import {
  Drawer,
  DrawerContent,
  DrawerDescription,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { SourceEditor } from "@workspace/ui/components/source-editor";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";

import type { SettingValueEntry, EffectiveSettingEntry } from "@/lib/settings-api";
import {
  fetchCurrentUserSetting,
  fetchSystemSetting,
  fetchEffectiveSetting,
  updateCurrentUserSetting,
  updateSystemSetting,
} from "@/lib/settings-api";

interface SystemSettingsDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  initialKey?: string;
  userSetting: SettingValueEntry | null;
  systemSetting: SettingValueEntry | null;
  effectiveSetting: EffectiveSettingEntry | null;
}

function formatJson(value: unknown): string {
  if (value === undefined) return "";
  return JSON.stringify(value, null, 2);
}

function parseJson(text: string): unknown {
  const trimmed = text.trim();
  return trimmed ? JSON.parse(trimmed) : null;
}

export function SystemSettingsDrawer({
  open,
  onOpenChange,
  initialKey = "dashboard.layout",
  userSetting: initialUser,
  systemSetting: initialSystem,
  effectiveSetting: initialEffective,
}: SystemSettingsDrawerProps) {
  const [key, setKey] = React.useState(initialKey);
  const [userSetting, setUserSetting] = React.useState(initialUser);
  const [systemSetting, setSystemSetting] = React.useState(initialSystem);
  const [effectiveSetting, setEffectiveSetting] = React.useState(initialEffective);
  const [userValue, setUserValue] = React.useState(() => formatJson(initialUser?.value));
  const [systemValue, setSystemValue] = React.useState(() => formatJson(initialSystem?.value));
  const [saving, setSaving] = React.useState(false);

  const loadSettings = React.useCallback(async (settingKey: string) => {
    const [user, system, effective] = await Promise.all([
      fetchCurrentUserSetting(settingKey).catch(() => null),
      fetchSystemSetting(settingKey).catch(() => null),
      fetchEffectiveSetting(settingKey).catch(() => null),
    ]);
    setUserSetting(user);
    setSystemSetting(system);
    setEffectiveSetting(effective);
    setUserValue(formatJson(user?.value));
    setSystemValue(formatJson(system?.value));
  }, []);

  const saveUser = async () => {
    setSaving(true);
    try {
      await updateCurrentUserSetting(key, parseJson(userValue));
      toast.success("个人设置已更新");
      await loadSettings(key);
    } catch (error) {
      toast.error("保存失败", { description: getErrorMessage(error) });
    } finally {
      setSaving(false);
    }
  };

  return (
    <Drawer open={open} onOpenChange={onOpenChange} direction="right">
      <DrawerContent className="w-full max-w-[72rem] p-0">
        <DrawerHeader className="sr-only">
          <DrawerTitle>系统设置</DrawerTitle>
          <DrawerDescription>按键读取并维护用户设置、系统设置与当前生效配置</DrawerDescription>
        </DrawerHeader>

        <div className="flex h-full min-h-0 flex-col gap-3 p-4">
          <div className="flex items-center gap-2">
            <Input
              value={key}
              onChange={(e) => setKey(e.target.value)}
              placeholder="设置键，如 dashboard.layout"
              className="flex-1"
            />
            <Button onClick={() => loadSettings(key)} variant="secondary">
              加载
            </Button>
          </div>

          <div className="flex min-h-0 flex-1 gap-3">
            <div className="flex min-w-0 flex-1 flex-col gap-2">
              <p className="text-[0.75rem] font-medium text-muted-foreground">生效设置</p>
              <SourceEditor
                value={formatJson(effectiveSetting?.value)}
                onChange={() => undefined}
                className="flex-1 min-h-[16rem]"
                defaultViewMode="preview"
              />
            </div>
            <div className="flex min-w-0 flex-1 flex-col gap-2">
              <div className="flex items-center justify-between">
                <p className="text-[0.75rem] font-medium text-muted-foreground">个人设置</p>
                <Button size="sm" onClick={saveUser} disabled={saving}>
                  {saving ? "保存中…" : "保存"}
                </Button>
              </div>
              <SourceEditor
                value={userValue}
                onChange={setUserValue}
                className="flex-1 min-h-[16rem]"
              />
            </div>
            <div className="flex min-w-0 flex-1 flex-col gap-2">
              <p className="text-[0.75rem] font-medium text-muted-foreground">系统设置</p>
              <SourceEditor
                value={systemValue}
                onChange={() => undefined}
                className="flex-1 min-h-[16rem]"
                defaultViewMode="preview"
              />
            </div>
          </div>
        </div>
      </DrawerContent>
    </Drawer>
  );
}
