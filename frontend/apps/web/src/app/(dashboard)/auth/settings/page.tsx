import { fetchAllSettings } from "@/lib/client/apis/settings-api";
import { fetchTagCategoryTree } from "@/lib/client/apis/tag-api";

import { SettingsPageClient } from "./settings-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "系统设置" };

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
