"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Badge } from "@workspace/ui/components/badge";
import type { SettingDef, SettingType } from "@workspace/domains-auth/infrastructure";

const SETTING_TYPE_LABELS: Record<SettingType, string> = {
  STRING: "文本",
  NUMBER: "数字",
  BOOLEAN: "开关",
  COLOR: "颜色",
  SELECT: "选择",
  JSON: "JSON",
};

interface SettingsListProps {
  settings: SettingDef[];
  selectedSettingId: string | null;
  onSelectSetting: (setting: SettingDef) => void;
  className?: string;
}

export function SettingsList({
  settings,
  selectedSettingId,
  onSelectSetting,
  className,
}: SettingsListProps) {
  return (
    <div className={cn("flex flex-col gap-1 overflow-y-auto", className)}>
      {settings.length === 0 && (
        <p className="px-2 py-4 text-center text-[0.8125rem] text-muted-foreground">
          该分类下暂无设置项
        </p>
      )}
      {settings.map((setting) => (
        <button
          key={setting.id}
          type="button"
          onClick={() => onSelectSetting(setting)}
          className={cn(
            "flex w-full items-center gap-2 rounded-[0.5rem] px-2 py-2 text-left text-[0.8125rem] transition-colors hover:bg-accent",
            selectedSettingId === setting.id &&
              "bg-accent font-medium text-accent-foreground",
          )}
        >
          <div className="min-w-0 flex-1">
            <div className="truncate">{setting.name}</div>
            <div className="truncate text-[0.75rem] text-muted-foreground">
              {setting.code}
            </div>
          </div>
          <Badge variant="secondary" className="shrink-0 text-[0.6875rem]">
            {SETTING_TYPE_LABELS[setting.settingType] || setting.settingType}
          </Badge>
        </button>
      ))}
    </div>
  );
}
