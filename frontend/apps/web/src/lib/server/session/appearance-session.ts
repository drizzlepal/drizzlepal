import type { NextResponse } from "next/server";
import { cookies } from "next/headers";

import { createSettingsApi } from "@workspace/domains-auth/infrastructure";

import type { AppearanceSetting, ThemeMode, ThemePreference } from "@/lib/models/appearance";
import { THEME_COOKIE, THEME_MODE_COOKIE, toAppearanceSetting } from "@/lib/models/appearance";

import { cookieOptions, expiredCookieOptions } from "./session";
import { serverFetch } from "../http/fetch";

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

export interface ThemeCookieOverride {
  /** 用户活动主题偏好（theme-init 脚本写入，localStorage 的 SSR 镜像）。 */
  pref: ThemePreference;
  /** 预解析的实际明暗；system 偏好也已按 OS 解析成 light/dark。 */
  mode: ThemeMode | null;
}

/**
 * 读取 theme-init 脚本写入的主题 cookie（见 lib/appearance.ts THEME_COOKIE 注释）。
 * 存在时优先于外观 cookie 里的 defaultTheme/enableSystemTheme —— 顶部导航的主题
 * 切换只写 localStorage，SSR 必须靠这份镜像才能渲染出与客户端一致的主题。
 */
export async function getThemeCookieOverride(): Promise<ThemeCookieOverride | null> {
  const store = await cookies();
  const prefRaw = store.get(THEME_COOKIE)?.value;
  const pref =
    prefRaw === "light" || prefRaw === "dark" || prefRaw === "system" ? prefRaw : null;
  if (!pref) return null;
  const modeRaw = store.get(THEME_MODE_COOKIE)?.value;
  const mode = modeRaw === "light" || modeRaw === "dark" ? modeRaw : null;
  return { pref, mode };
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

/**
 * 外观 cookie 只放 SSR 需要的最小集合（品牌标题 + http(s) 图标 URL）。
 * 完整外观记录（含 base64 上传图标、全部颜色树）可能超过 4KB 单 cookie 上限，
 * 浏览器会静默丢弃超限 Set-Cookie，导致 SSR 品牌永远回落默认。
 * 上传的图标存为 att:<attachmentId> 引用（不进 data URL，避免超限），
 * 由 generateMetadata 凭 token 换预签名直链。
 */
export function serializeBrandingCookie(setting: AppearanceSetting | null): string {
  const branding = isRecord(setting) && isRecord(setting.branding) ? setting.branding : {};
  const icons = isRecord(branding.icons) ? branding.icons : {};
  const slimIcons: Record<string, string> = {};
  for (const [key, value] of Object.entries(icons)) {
    if (typeof value !== "string" || value === "") continue;
    // 站内绝对路径：可直接用；att:<attachmentId>：内容附件引用，很短，SSR 凭 token 换直链
    if (value.startsWith("att:") || (value.startsWith("/") && !value.startsWith("//"))) {
      slimIcons[key] = value;
    }
  }
  const slim: Record<string, unknown> = { icons: slimIcons };
  if (typeof branding.title === "string" && branding.title !== "") slim.title = branding.title;
  return serializeAppearanceSetting(slim);
}

export function setBrandingCookie(response: NextResponse, setting: AppearanceSetting | null) {
  if (!setting) {
    response.cookies.set(APPEARANCE_COOKIE, "", expiredCookieOptions);
    return;
  }
  response.cookies.set(APPEARANCE_COOKIE, serializeBrandingCookie(setting), appearanceCookieOptions);
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

/**
 * 读取后端生效外观，并区分「后端已成功返回」与「请求失败」：
 * 后端明确返回空值时代表没有已保存外观（应使用默认外观），不能回落到可能过期的 cookie。
 */
export async function resolveEffectiveAppearanceSetting(token: string): Promise<{
  ok: boolean;
  setting: AppearanceSetting | null;
}> {
  const api = createSettingsApi((path, options) =>
    serverFetch(path, {
      ...options,
      token,
    }),
  );

  try {
    const effective = await api.fetchEffectiveSetting(APPEARANCE_SETTING_KEY);
    return { ok: true, setting: toAppearanceSetting(effective?.value) };
  } catch {
    return { ok: false, setting: null };
  }
}

export async function fetchEffectiveAppearanceSetting(token: string) {
  const { setting } = await resolveEffectiveAppearanceSetting(token);
  return setting;
}

export async function syncAppearanceCookie(response: NextResponse, token: string) {
  const setting = await fetchEffectiveAppearanceSetting(token);
  setAppearanceCookie(response, setting);
  return setting;
}
