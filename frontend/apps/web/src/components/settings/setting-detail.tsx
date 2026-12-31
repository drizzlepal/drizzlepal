"use client";

import * as React from "react";
import { toast } from "@workspace/ui/lib/sonner";
import { Button } from "@workspace/ui/components/button";
import {
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
} from "@workspace/ui/components/tabs";
import { Badge } from "@workspace/ui/components/badge";

import { getErrorMessage } from "@workspace/commons/errors";
import type {
  SettingDef,
  EffectiveSettingEntry,
  SettingValueEntry,
} from "@/lib/client/apis/settings-api";
import {
  updateCurrentUserSetting,
  updateSystemSetting,
} from "@/lib/client/apis/settings-api";
import { SettingTypeInput } from "./setting-type-input";

const SETTING_TYPE_LABELS: Record<string, string> = {
  STRING: "文本",
  NUMBER: "数字",
  BOOLEAN: "开关",
  COLOR: "颜色",
  SELECT: "选择",
  JSON: "JSON",
};

interface SettingDetailProps {
  setting: SettingDef;
  effectiveSetting: EffectiveSettingEntry | null;
  userSetting: SettingValueEntry | null;
  systemSetting: SettingValueEntry | null;
  onRefresh: () => void;
}

function SettingRow({
  label,
  children,
}: {
  label: string;
  children: React.ReactNode;
}) {
  return (
    <div className="flex items-center gap-3 py-2">
      <span className="w-[6rem] shrink-0 text-[0.8125rem] text-muted-foreground">
        {label}
      </span>
      <div className="min-w-0 flex-1">{children}</div>
    </div>
  );
}

function EffectiveValueView({ value }: { value: unknown }) {
  if (value == null) {
    return (
      <p className="text-[0.8125rem] text-muted-foreground">暂无生效配置</p>
    );
  }
  if (typeof value === "object") {
    return (
      <pre className="rounded-[0.5rem] bg-muted p-3 font-mono text-[0.8125rem] overflow-auto max-h-[16rem]">
        {JSON.stringify(value, null, 2)}
      </pre>
    );
  }
  return <p className="text-[0.8125rem]">{String(value)}</p>;
}

export function SettingDetail({
  setting,
  effectiveSetting,
  userSetting,
  systemSetting,
  onRefresh,
}: SettingDetailProps) {
  const [userValue, setUserValue] = React.useState<unknown>(
    () => userSetting?.value ?? null,
  );
  const [systemValue, setSystemValue] = React.useState<unknown>(
    () => systemSetting?.value ?? null,
  );
  const [savingUser, setSavingUser] = React.useState(false);
  const [savingSystem, setSavingSystem] = React.useState(false);

  React.useEffect(() => {
    setUserValue(userSetting?.value ?? null);
    setSystemValue(systemSetting?.value ?? null);
  }, [userSetting?.value, systemSetting?.value]);

  const handleSaveUser = async () => {
    setSavingUser(true);
    try {
      await updateCurrentUserSetting(setting.code, userValue);
      toast.success("个人设置已更新");
      onRefresh();
    } catch (error) {
      toast.error("保存失败", { description: getErrorMessage(error) });
    } finally {
      setSavingUser(false);
    }
  };

  const handleSaveSystem = async () => {
    setSavingSystem(true);
    try {
      await updateSystemSetting(setting.code, systemValue);
      toast.success("系统设置已更新");
      onRefresh();
    } catch (error) {
      toast.error("保存失败", { description: getErrorMessage(error) });
    } finally {
      setSavingSystem(false);
    }
  };

  return (
    <div className="flex flex-col gap-3">
      {/* Setting metadata */}
      <div className="rounded-[0.75rem] border border-border/70 bg-card/70 p-3 shadow-sm backdrop-blur">
        <div className="flex items-center gap-2 mb-2">
          <h3 className="text-[0.9375rem] font-semibold">{setting.name}</h3>
          <Badge variant="outline" className="text-[0.6875rem]">
            {SETTING_TYPE_LABELS[setting.settingType] || setting.settingType}
          </Badge>
          {setting.required && (
            <Badge variant="destructive" className="text-[0.6875rem]">
              必填
            </Badge>
          )}
        </div>
        {setting.description && (
          <p className="text-[0.8125rem] text-muted-foreground">
            {setting.description}
          </p>
        )}
        <SettingRow label="编码">
          <code className="text-[0.8125rem]">{setting.code}</code>
        </SettingRow>
        <SettingRow label="占位符">
          <span className="text-[0.8125rem] text-muted-foreground">
            {setting.placeholder || "-"}
          </span>
        </SettingRow>
        <SettingRow label="选项">
          <span className="text-[0.8125rem] text-muted-foreground line-clamp-2">
            {setting.options || "-"}
          </span>
        </SettingRow>
      </div>

      {/* Value tabs */}
      <Tabs defaultValue="effective" className="min-h-0 flex-1">
        <TabsList>
          <TabsTrigger value="effective">生效设置</TabsTrigger>
          <TabsTrigger value="user">个人设置</TabsTrigger>
          <TabsTrigger value="system">系统设置</TabsTrigger>
        </TabsList>

        <TabsContent value="effective" className="min-h-0 w-full">
          <div className="flex min-h-[12rem] w-full flex-col rounded-[0.75rem] border border-border/70 bg-card/70 p-3 shadow-sm backdrop-blur">
            <p className="mb-2 text-[0.75rem] text-muted-foreground">
              用户设置覆盖系统设置后的最终结果
            </p>
            <EffectiveValueView value={effectiveSetting?.value} />
          </div>
        </TabsContent>

        <TabsContent value="user" className="min-h-0 w-full">
          <div className="flex min-h-[12rem] w-full flex-col rounded-[0.75rem] border border-border/70 bg-card/70 p-3 shadow-sm backdrop-blur">
            <div className="mb-2 flex items-center justify-between">
              <p className="text-[0.75rem] text-muted-foreground">
                当前登录用户私有配置
              </p>
              <Button size="sm" onClick={handleSaveUser} disabled={savingUser}>
                {savingUser ? "保存中…" : "保存"}
              </Button>
            </div>
            <SettingTypeInput
              settingType={setting.settingType}
              value={userValue}
              onChange={setUserValue}
              options={setting.options}
              placeholder={setting.placeholder}
            />
          </div>
        </TabsContent>

        <TabsContent value="system" className="min-h-0 w-full">
          <div className="flex min-h-[12rem] w-full flex-col rounded-[0.75rem] border border-border/70 bg-card/70 p-3 shadow-sm backdrop-blur">
            <div className="mb-2 flex items-center justify-between">
              <p className="text-[0.75rem] text-muted-foreground">
                系统级默认配置
              </p>
              <Button
                size="sm"
                onClick={handleSaveSystem}
                disabled={savingSystem}
              >
                {savingSystem ? "保存中…" : "保存"}
              </Button>
            </div>
            <SettingTypeInput
              settingType={setting.settingType}
              value={systemValue}
              onChange={setSystemValue}
              options={setting.options}
              placeholder={setting.placeholder}
            />
          </div>
        </TabsContent>
      </Tabs>
    </div>
  );
}
