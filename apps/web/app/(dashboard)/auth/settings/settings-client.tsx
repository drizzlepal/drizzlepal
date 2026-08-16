"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { SourceEditor } from "@workspace/ui/components/source-editor";

import { AdminToolbar } from "@/components/auth/admin-toolbar";
import { getErrorMessage } from "@workspace/commons/errors";
import type { EffectiveSettingResponse, SettingResponse } from "@/lib/settings-api";
import { updateCurrentUserSetting, updateSystemSetting } from "@/lib/settings-api";

function formatJson(value: unknown): string {
  if (value === undefined) return "";
  return JSON.stringify(value, null, 2);
}

function parseJson(text: string): unknown {
  const trimmed = text.trim();
  return trimmed ? JSON.parse(trimmed) : null;
}

interface Props {
  initialKey: string;
  userSetting: SettingResponse | null;
  systemSetting: SettingResponse | null;
  effectiveSetting: EffectiveSettingResponse | null;
}

export function AuthSettingsClient({
  initialKey,
  userSetting,
  systemSetting,
  effectiveSetting,
}: Props) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();
  const [keyInput, setKeyInput] = React.useState(initialKey);
  const [userValue, setUserValue] = React.useState(() => formatJson(userSetting?.value));
  const [systemValue, setSystemValue] = React.useState(() => formatJson(systemSetting?.value));
  const [savingUser, setSavingUser] = React.useState(false);
  const [savingSystem, setSavingSystem] = React.useState(false);

  React.useEffect(() => {
    setKeyInput(initialKey);
    setUserValue(formatJson(userSetting?.value));
    setSystemValue(formatJson(systemSetting?.value));
  }, [initialKey, systemSetting?.value, userSetting?.value]);

  const queryKey = initialKey;

  const refreshForKey = React.useCallback(
    (nextKey: string) => {
      const value = nextKey.trim();
      startTransition(() => {
        router.replace(value ? `${pathname}?key=${encodeURIComponent(value)}` : pathname, {
          scroll: false,
        });
      });
    },
    [pathname, router],
  );

  const saveUser = async () => {
    await updateCurrentUserSetting(queryKey, { value: parseJson(userValue) });
    toast.success("个人设置已更新");
    startTransition(() => router.refresh());
  };

  const saveSystem = async () => {
    await updateSystemSetting(queryKey, { value: parseJson(systemValue) });
    toast.success("系统设置已更新");
    startTransition(() => router.refresh());
  };

  return (
    <div className="flex h-full min-h-0 flex-col gap-4 p-4">
      <AdminToolbar
        title="设置管理"
        description="按键读取并维护用户设置、系统设置与当前生效配置"
        keyword={keyInput}
        onKeywordChange={setKeyInput}
        onCreate={() => refreshForKey(keyInput)}
        createLabel="查询设置"
      />

      <div className="grid gap-3 rounded-[1rem] border border-border/70 bg-card/70 p-4 shadow-sm backdrop-blur">
        <div className="grid gap-2 sm:grid-cols-[1fr_auto] sm:items-end">
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="setting-key">
              设置键
            </label>
            <Input
              id="setting-key"
              value={keyInput}
              onChange={(event) => setKeyInput(event.target.value)}
              placeholder="例如：dashboard.layout"
            />
          </div>
          <Button onClick={() => refreshForKey(keyInput)} disabled={isPending || !keyInput.trim()}>
            {isPending ? "加载中…" : "加载"}
          </Button>
        </div>
      </div>

      <Tabs defaultValue="effective" className="min-h-0 flex-1">
        <TabsList>
          <TabsTrigger value="effective">生效设置</TabsTrigger>
          <TabsTrigger value="user">个人设置</TabsTrigger>
          <TabsTrigger value="system">系统设置</TabsTrigger>
        </TabsList>

        <TabsContent value="effective" className="min-h-0">
          <div className="flex h-full min-h-[24rem] flex-col rounded-[1rem] border border-border/70 bg-card/70 p-4 shadow-sm backdrop-blur">
            <div className="mb-3 flex items-center justify-between gap-3">
              <div>
                <h2 className="text-sm font-semibold">当前生效设置</h2>
                <p className="mt-1 text-xs text-muted-foreground">用户设置覆盖系统设置后的最终结果</p>
              </div>
            </div>
            <SourceEditor
              value={formatJson(effectiveSetting?.value)}
              onChange={() => undefined}
              className="h-[26rem]"
              defaultViewMode="preview"
              placeholder="该设置键暂无生效配置"
            />
          </div>
        </TabsContent>

        <TabsContent value="user" className="min-h-0">
          <div className="flex h-full min-h-[24rem] flex-col rounded-[1rem] border border-border/70 bg-card/70 p-4 shadow-sm backdrop-blur">
            <div className="mb-3 flex items-center justify-between gap-3">
              <div>
                <h2 className="text-sm font-semibold">个人设置</h2>
                <p className="mt-1 text-xs text-muted-foreground">当前登录用户私有配置，保存内容需是合法 JSON</p>
              </div>
              <Button
                onClick={() => {
                  setSavingUser(true);
                  saveUser()
                    .catch((error) => {
                      toast.error("保存失败", {
                        description: getErrorMessage(error, "请检查 JSON 格式或稍后重试"),
                      });
                    })
                    .finally(() => setSavingUser(false));
                }}
                disabled={savingUser || !queryKey}
              >
                {savingUser ? "保存中…" : "保存个人设置"}
              </Button>
            </div>
            <SourceEditor
              value={userValue}
              onChange={setUserValue}
              className="h-[26rem]"
              placeholder='例如：{\n  "layout": "compact"\n}'
            />
          </div>
        </TabsContent>

        <TabsContent value="system" className="min-h-0">
          <div className="flex h-full min-h-[24rem] flex-col rounded-[1rem] border border-border/70 bg-card/70 p-4 shadow-sm backdrop-blur">
            <div className="mb-3 flex items-center justify-between gap-3">
              <div>
                <h2 className="text-sm font-semibold">系统设置</h2>
                <p className="mt-1 text-xs text-muted-foreground">系统级默认配置，所有用户都会继承这一层</p>
              </div>
              <Button
                onClick={() => {
                  setSavingSystem(true);
                  saveSystem()
                    .catch((error) => {
                      toast.error("保存失败", {
                        description: getErrorMessage(error, "请检查 JSON 格式或稍后重试"),
                      });
                    })
                    .finally(() => setSavingSystem(false));
                }}
                disabled={savingSystem || !queryKey}
              >
                {savingSystem ? "保存中…" : "保存系统设置"}
              </Button>
            </div>
            <SourceEditor
              value={systemValue}
              onChange={setSystemValue}
              className="h-[26rem]"
              placeholder='例如：{\n  "layout": "comfortable"\n}'
            />
          </div>
        </TabsContent>
      </Tabs>
    </div>
  );
}
