import {
  fetchCurrentUserSetting,
  fetchEffectiveSetting,
  fetchSystemSetting,
} from "@/lib/settings-api";

import { AuthSettingsClient } from "./settings-client";

export const dynamic = "force-dynamic";

interface PageProps {
  searchParams: Promise<{ key?: string }>;
}

const DEFAULT_KEY = "dashboard.layout";

export default async function AuthSettingsPage({ searchParams }: PageProps) {
  const params = await searchParams;
  const key = params.key?.trim() || DEFAULT_KEY;

  const [userSetting, systemSetting, effectiveSetting] = await Promise.all([
    fetchCurrentUserSetting(key).catch(() => null),
    fetchSystemSetting(key).catch(() => null),
    fetchEffectiveSetting(key).catch(() => null),
  ]);

  return (
    <AuthSettingsClient
      initialKey={key}
      userSetting={userSetting}
      systemSetting={systemSetting}
      effectiveSetting={effectiveSetting}
    />
  );
}
