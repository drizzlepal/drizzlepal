import type { NextResponse } from "next/server";
import { cookies } from "next/headers";

import { createSettingsApi } from "@workspace/domains-auth/infrastructure";

import type { AppearanceSetting } from "@/lib/appearance";
import { toAppearanceSetting } from "@/lib/appearance";

import { cookieOptions, expiredCookieOptions } from "./session";
import { serverFetch } from "./fetch";

export const APPEARANCE_COOKIE = "drizzlepal_appearance";
export const APPEARANCE_SETTING_KEY = "ui.appearance";

export const appearanceCookieOptions = {
  ...cookieOptions,
  // 30 天：不重新登录也能持续生效；后端 ui.appearance 用户设置为权威源，
  // 登录/刷新令牌时会重新同步。
  maxAge: 60 * 60 * 24 * 30,
};

export function serializeAppearanceSetting(setting: AppearanceSetting): string {
  return JSON.stringify(setting);
}

export function parseAppearanceSetting(raw: string | undefined): AppearanceSetting | null {
  if (!raw) return null;
  try {
    return toAppearanceSetting(JSON.parse(raw));
  } catch {
    return null;
  }
}

export async function getAppearanceSettingFromCookie(): Promise<AppearanceSetting | null> {
  const store = await cookies();
  return parseAppearanceSetting(store.get(APPEARANCE_COOKIE)?.value);
}

export function setAppearanceCookie(response: NextResponse, setting: AppearanceSetting | null) {
  if (!setting) {
    response.cookies.set(APPEARANCE_COOKIE, "", expiredCookieOptions);
    return;
  }
  response.cookies.set(
    APPEARANCE_COOKIE,
    serializeAppearanceSetting(setting),
    appearanceCookieOptions,
  );
}

export async function fetchEffectiveAppearanceSetting(token: string) {
  const api = createSettingsApi((path, options) =>
    serverFetch(path, {
      ...options,
      token,
    }),
  );

  const effective = await api.fetchEffectiveSetting(APPEARANCE_SETTING_KEY).catch(() => null);
  return toAppearanceSetting(effective?.value);
}

export async function syncAppearanceCookie(response: NextResponse, token: string) {
  const setting = await fetchEffectiveAppearanceSetting(token);
  setAppearanceCookie(response, setting);
  return setting;
}
