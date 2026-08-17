"use client";

import * as React from "react";
import { Loader2, Palette } from "lucide-react";

import { toast } from "@workspace/ui/lib/sonner";
import { Button } from "@workspace/ui/components/button";
import {
  Drawer,
  DrawerContent,
  DrawerDescription,
  DrawerFooter,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";
import { ResizableContainer } from "@workspace/ui/components/resizable-container";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { SourceEditor } from "@workspace/ui/components/source-editor";

import { getErrorMessage } from "@workspace/commons/errors";

import { useAppearance } from "@/components/appearance-provider";
import { isRecord, toAppearanceSetting, type AppearanceSetting } from "@/lib/appearance";
import {
  fetchCurrentUserSetting,
  fetchEffectiveSetting,
  fetchSystemSetting,
  updateCurrentUserSetting,
  updateSystemSetting,
  type SettingResponse,
} from "@/lib/settings-api";

const SETTING_KEY = "ui.appearance";

function formatJson(value: unknown): string {
  if (value === undefined) return "";
  return JSON.stringify(value, null, 2);
}

function parseJson(text: string): AppearanceSetting | null {
  const trimmed = text.trim();
  if (!trimmed) return null;
  return toAppearanceSetting(JSON.parse(trimmed));
}

interface AppearanceSettingsDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function AppearanceSettingsDrawer({
  open,
  onOpenChange,
}: AppearanceSettingsDrawerProps) {
  const { setAppearance } = useAppearance();
  const [loading, setLoading] = React.useState(true);
  const [savingUser, setSavingUser] = React.useState(false);
  const [savingSystem, setSavingSystem] = React.useState(false);
  const [userSetting, setUserSetting] = React.useState<SettingResponse | null>(null);
  const [systemSetting, setSystemSetting] = React.useState<SettingResponse | null>(null);
  const [effectiveSetting, setEffectiveSetting] = React.useState<SettingResponse | null>(null);
  const [userEditor, setUserEditor] = React.useState("");
  const [systemEditor, setSystemEditor] = React.useState("");

  const effectiveValue = React.useMemo(
    () => (isRecord(effectiveSetting?.value) ? effectiveSetting.value : null),
    [effectiveSetting?.value],
  );

  const reload = React.useCallback(async () => {
    setLoading(true);
    try {
      const [user, system, effective] = await Promise.all([
        fetchCurrentUserSetting(SETTING_KEY).catch(() => null),
        fetchSystemSetting(SETTING_KEY).catch(() => null),
        fetchEffectiveSetting(SETTING_KEY).catch(() => null),
      ]);
      setUserSetting(user);
      setSystemSetting(system);
      setEffectiveSetting(
        effective
          ? {
              key: effective.key,
              value: effective.value,
            }
          : null,
      );
      setUserEditor(formatJson(user?.value));
      setSystemEditor(formatJson(system?.value));
      setAppearance(isRecord(effective?.value) ? effective.value : null);
    } finally {
      setLoading(false);
    }
  }, [setAppearance]);

  React.useEffect(() => {
    reload().catch(() => undefined);
  }, [reload]);

  const preview = React.useCallback(
    (text: string, fallback: AppearanceSetting | null) => {
      try {
        setAppearance(parseJson(text) ?? fallback);
      } catch {
        // ignore invalid JSON while typing; keep previous applied appearance
      }
    },
    [setAppearance],
  );

  const handleClose = (nextOpen: boolean) => {
    if (!nextOpen) {
      setAppearance(effectiveValue);
      setUserEditor(formatJson(userSetting?.value));
      setSystemEditor(formatJson(systemSetting?.value));
    }
    onOpenChange(nextOpen);
  };

  return (
    <Drawer open={open} onOpenChange={handleClose} direction="right">
      <DrawerContent className="w-full max-w-[36rem]">
        <DrawerHeader>
          <DrawerTitle className="flex items-center gap-2">
            <Palette className="size-5 text-primary" />
            外观设置
          </DrawerTitle>
          <DrawerDescription>
            编辑并实时预览 `ui.appearance`。保存个人设置会覆盖系统设置，保存系统设置会影响默认外观。
          </DrawerDescription>
        </DrawerHeader>

        <div className="flex min-h-0 flex-1 flex-col gap-4 px-5 pb-5">
          {loading ? (
            <div className="flex min-h-[18rem] items-center justify-center gap-2 text-sm text-muted-foreground">
              <Loader2 className="size-4 animate-spin" />
              正在加载外观配置…
            </div>
          ) : (
            <Tabs
              defaultValue="effective"
              placement="left-top"
              className="min-h-0 flex-1 items-stretch"
            >
              <div className="flex min-h-0 flex-1 overflow-hidden rounded-(--neu-radius-lg)">
                <ResizableContainer defaultSize={9.5} minSize={8.5} className="h-full shrink-0">
                  <TabsList className="h-full w-full rounded-(--neu-radius-md)">
                    <TabsTrigger value="effective">生效配置</TabsTrigger>
                    <TabsTrigger value="user">个人覆盖</TabsTrigger>
                    <TabsTrigger value="system">系统默认</TabsTrigger>
                  </TabsList>
                </ResizableContainer>

                <div className="min-h-0 flex-1 pl-2">
                  <TabsContent value="effective" className="h-full min-h-0">
                    <SourceEditor
                      value={formatJson(effectiveSetting?.value)}
                      onChange={() => undefined}
                      defaultViewMode="preview"
                      className="h-[34rem]"
                      placeholder="当前没有生效的外观配置"
                    />
                  </TabsContent>

                  <TabsContent value="user" className="h-full min-h-0">
                    <SourceEditor
                      value={userEditor}
                      onChange={(next) => {
                        setUserEditor(next);
                        preview(next, effectiveValue);
                      }}
                      className="h-[34rem]"
                      placeholder='例如：{\n  "defaultTheme": "dark"\n}'
                    />
                  </TabsContent>

                  <TabsContent value="system" className="h-full min-h-0">
                    <SourceEditor
                      value={systemEditor}
                      onChange={(next) => {
                        setSystemEditor(next);
                        preview(next, effectiveValue);
                      }}
                      className="h-[34rem]"
                      placeholder='例如：{\n  "defaultTheme": "dark"\n}'
                    />
                  </TabsContent>
                </div>
              </div>
            </Tabs>
          )}
        </div>

        <DrawerFooter className="sm:flex-row sm:items-center sm:justify-between">
          <div className="text-xs text-muted-foreground">设置键：{SETTING_KEY}</div>
          <div className="flex items-center gap-2">
            <Button variant="outline" onClick={() => reload().catch(() => undefined)} disabled={loading}>
              重新加载
            </Button>
            <Button
              variant="outline"
              onClick={() => {
                setSavingUser(true);
                updateCurrentUserSetting(SETTING_KEY, { value: parseJson(userEditor) })
                  .then(() => {
                    toast.success("个人外观设置已保存");
                    return reload();
                  })
                  .catch((error) => {
                    toast.error("保存失败", {
                      description: getErrorMessage(error, "请检查 JSON 格式或稍后重试"),
                    });
                  })
                  .finally(() => setSavingUser(false));
              }}
              disabled={savingUser || loading}
            >
              {savingUser ? "保存中…" : "保存个人设置"}
            </Button>
            <Button
              onClick={() => {
                setSavingSystem(true);
                updateSystemSetting(SETTING_KEY, { value: parseJson(systemEditor) })
                  .then(() => {
                    toast.success("系统外观设置已保存");
                    return reload();
                  })
                  .catch((error) => {
                    toast.error("保存失败", {
                      description: getErrorMessage(error, "请检查 JSON 格式或稍后重试"),
                    });
                  })
                  .finally(() => setSavingSystem(false));
              }}
              disabled={savingSystem || loading}
            >
              {savingSystem ? "保存中…" : "保存系统设置"}
            </Button>
          </div>
        </DrawerFooter>
      </DrawerContent>
    </Drawer>
  );
}
