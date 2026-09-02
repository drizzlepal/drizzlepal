import { fetchAllSettings } from "@/lib/settings-api";
import { fetchTagCategoryTree } from "@/lib/tag-api";

import { SettingsPageClient } from "./settings-client";

export const dynamic = "force-dynamic";

export default async function AuthSettingsPage() {
  const [settings, tagCategories] = await Promise.all([
    fetchAllSettings().catch(() => []),
    fetchTagCategoryTree().catch(() => []),
  ]);

  return (
    <SettingsPageClient
      initialSettings={settings}
      tagCategories={tagCategories}
    />
  );
}
