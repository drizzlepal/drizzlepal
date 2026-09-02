"use client";

import * as React from "react";
import { useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";

import { AdminToolbar } from "@/components/auth/admin-toolbar";
import { SettingsTree, SettingsList, SettingDetail } from "@/components/settings";
import type { SettingDef, SettingValueEntry, EffectiveSettingEntry } from "@/lib/settings-api";
import { fetchAllSettings, fetchCurrentUserSetting, fetchSystemSetting, fetchEffectiveSetting } from "@/lib/settings-api";

import type { TagCategoryTreeNode } from "@workspace/domains-tag/infrastructure";

interface Props {
  initialSettings: SettingDef[];
  tagCategories: TagCategoryTreeNode[];
}

interface SettingsState {
  userSettings: Record<string, SettingValueEntry | null>;
  systemSettings: Record<string, SettingValueEntry | null>;
  effectiveSettings: Record<string, EffectiveSettingEntry | null>;
}

function buildCategoryTree(categories: TagCategoryTreeNode[], settings: SettingDef[]) {
  const tagSettingCounts = new Map<string, number>();
  for (const s of settings) {
    for (const tagId of s.tagIds || []) {
      tagSettingCounts.set(tagId, (tagSettingCounts.get(tagId) || 0) + 1);
    }
  }

  function mapNode(node: TagCategoryTreeNode): {
    id: string;
    name: string;
    settingCount?: number;
    children: ReturnType<typeof mapNode>[];
  } {
    return {
      id: node.id,
      name: node.name,
      settingCount: tagSettingCounts.get(node.id),
      children: (node.children || []).map(mapNode),
    };
  }

  return categories.map(mapNode);
}

export function SettingsPageClient({ initialSettings, tagCategories }: Props) {
  const router = useRouter();
  const [settings, setSettings] = React.useState<SettingDef[]>(initialSettings);
  const [selectedCategoryId, setSelectedCategoryId] = React.useState<string | null>(null);
  const [selectedSetting, setSelectedSetting] = React.useState<SettingDef | null>(null);
  const [settingsState, setSettingsState] = React.useState<SettingsState>({
    userSettings: {},
    systemSettings: {},
    effectiveSettings: {},
  });
  const [keyword, setKeyword] = React.useState("");

  const categoryTree = React.useMemo(
    () => buildCategoryTree(tagCategories, settings),
    [tagCategories, settings],
  );

  const filteredSettings = React.useMemo(() => {
    let list = settings;
    if (selectedCategoryId) {
      list = list.filter((s) => s.tagIds?.includes(selectedCategoryId));
    }
    if (keyword.trim()) {
      const q = keyword.trim().toLowerCase();
      list = list.filter(
        (s) =>
          s.name.toLowerCase().includes(q) ||
          s.code.toLowerCase().includes(q) ||
          s.description?.toLowerCase().includes(q),
      );
    }
    return list;
  }, [settings, selectedCategoryId, keyword]);

  const loadSettingValues = React.useCallback(
    async (code: string) => {
      const [user, system, effective] = await Promise.all([
        fetchCurrentUserSetting(code).catch(() => null),
        fetchSystemSetting(code).catch(() => null),
        fetchEffectiveSetting(code).catch(() => null),
      ]);
      setSettingsState((prev) => ({
        userSettings: { ...prev.userSettings, [code]: user },
        systemSettings: { ...prev.systemSettings, [code]: system },
        effectiveSettings: { ...prev.effectiveSettings, [code]: effective },
      }));
    },
    [],
  );

  const handleSelectSetting = React.useCallback(
    (setting: SettingDef) => {
      setSelectedSetting(setting);
      loadSettingValues(setting.code);
    },
    [loadSettingValues],
  );

  const handleRefresh = React.useCallback(() => {
    if (selectedSetting) {
      loadSettingValues(selectedSetting.code);
    }
  }, [selectedSetting, loadSettingValues]);

  const handleRefreshSettings = React.useCallback(async () => {
    const updated = await fetchAllSettings().catch(() => null);
    if (updated) setSettings(updated);
    handleRefresh();
  }, [handleRefresh]);

  const handleCreate = React.useCallback(async () => {
    setSettings(await fetchAllSettings().catch(() => settings));
  }, [settings]);

  return (
    <div className="flex h-full min-h-0 flex-col gap-4 p-4">
      <AdminToolbar
        title="系统设置"
        description="通过标签分类浏览设置项，支持生效/个人/系统三级配置"
        keyword={keyword}
        onKeywordChange={setKeyword}
        onCreate={handleRefreshSettings}
        createLabel="刷新"
      />

      <div className="flex min-h-0 flex-1 gap-3">
        {/* Left: Tag category tree */}
        <div className="flex w-[14rem] shrink-0 flex-col rounded-[0.75rem] border border-border/70 bg-card/70 p-2 shadow-sm backdrop-blur">
          <h3 className="mb-1 px-2 pt-1 text-[0.75rem] font-medium text-muted-foreground">
            设置分类
          </h3>
          <SettingsTree
            categories={categoryTree}
            selectedCategoryId={selectedCategoryId}
            onSelectCategory={setSelectedCategoryId}
            className="flex-1"
          />
        </div>

        {/* Center: Settings list */}
        <div className="flex w-[18rem] shrink-0 flex-col rounded-[0.75rem] border border-border/70 bg-card/70 p-2 shadow-sm backdrop-blur">
          <h3 className="mb-1 px-2 pt-1 text-[0.75rem] font-medium text-muted-foreground">
            设置项 ({filteredSettings.length})
          </h3>
          <SettingsList
            settings={filteredSettings}
            selectedSettingId={selectedSetting?.id ?? null}
            onSelectSetting={handleSelectSetting}
            className="flex-1"
          />
        </div>

        {/* Right: Setting detail */}
        <div className="min-w-0 flex-1 rounded-[0.75rem] border border-border/70 bg-card/70 p-3 shadow-sm backdrop-blur">
          {selectedSetting ? (
            <SettingDetail
              setting={selectedSetting}
              effectiveSetting={settingsState.effectiveSettings[selectedSetting.code] ?? null}
              userSetting={settingsState.userSettings[selectedSetting.code] ?? null}
              systemSetting={settingsState.systemSettings[selectedSetting.code] ?? null}
              onRefresh={handleRefresh}
            />
          ) : (
            <div className="flex h-full items-center justify-center text-[0.875rem] text-muted-foreground">
              请从左侧选择一个设置项
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
