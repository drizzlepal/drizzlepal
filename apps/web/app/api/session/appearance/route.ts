import { NextRequest, NextResponse } from "next/server";

import { getErrorMessage } from "@workspace/commons/errors";
import { createSettingsApi } from "@workspace/domains-auth/infrastructure";

import { serverFetch } from "@/lib/server/fetch";
import { getAccessToken } from "@/lib/server/session";
import {
  APPEARANCE_SETTING_KEY,
  fetchEffectiveAppearanceSetting,
  setAppearanceCookie,
  setBrandingCookie,
} from "@/lib/server/appearance-session";
import { toAppearanceSetting } from "@/lib/appearance";
import { resolveBrandingIcons } from "@/lib/server/branding-assets";

/**
 * 读取当前生效外观（系统 + 用户合并）。登录后 SPA 不会重跑 SSR 读 cookie，
 * 客户端用该接口主动拉取并应用，避免登录后要手动刷新。
 */
export async function GET() {
  const token = await getAccessToken();
  if (!token) {
    return NextResponse.json({ message: "当前未登录" }, { status: 401 });
  }
  try {
    const setting = await fetchEffectiveAppearanceSetting(token);
    // 读取时同步外观 cookie：保存/登录后任何调用方（含外观设置保存完成的回读）
    // 都能让 SSR 的 generateMetadata 立即读到最新标题/图标，无需重新登录
    const response = NextResponse.json({ success: true, data: setting });
    setBrandingCookie(response, toAppearanceSetting(setting));
    return response;
  } catch (error) {
    return NextResponse.json(
      { message: getErrorMessage(error, "读取外观设置失败") },
      { status: 502 },
    );
  }
}

/**
 * 保存当前用户的外观设置：
 * 1. 写入后端用户级设置（ui.appearance），重新登录后仍可恢复；
 * 2. 同步更新 drizzlepal_appearance cookie，刷新页面（SSR）立即生效，无需重新登录。
 * body 为 null 时表示重置（cookie 置空，回到默认外观）。
 */
export async function PUT(request: NextRequest) {
  const token = await getAccessToken();
  if (!token) {
    return NextResponse.json({ message: "当前未登录" }, { status: 401 });
  }

  const body = await request.json().catch(() => null);
  const setting = toAppearanceSetting(body);

  const settingsApi = createSettingsApi((path, options) =>
    serverFetch(path, { ...options, token }),
  );
  try {
    await settingsApi.updateCurrentUserSetting(APPEARANCE_SETTING_KEY, setting);
  } catch (error) {
    return NextResponse.json(
      { message: getErrorMessage(error, "保存外观设置失败") },
      { status: 502 },
    );
  }

  const response = NextResponse.json({ success: true, data: setting });
  setBrandingCookie(response, setting);
  return response;
}
