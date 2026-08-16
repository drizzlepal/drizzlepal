"use server";

import { cookies } from "next/headers";

import { createSettingsApi } from "@workspace/domains-auth/infrastructure";

import { serverFetch } from "./server/fetch";
import { toAppearanceSetting } from "./appearance";
import {
  APPEARANCE_COOKIE,
  APPEARANCE_SETTING_KEY,
  appearanceCookieOptions,
  serializeAppearanceSetting,
} from "./server/appearance-session";

const api = createSettingsApi(serverFetch);

export const fetchCurrentUserSetting = api.fetchCurrentUserSetting;
export const fetchSystemSetting = api.fetchSystemSetting;
export const fetchEffectiveSetting = api.fetchEffectiveSetting;

async function syncAppearanceCookieIfNeeded(key: string) {
  if (key !== APPEARANCE_SETTING_KEY) return;
  const effective = await api.fetchEffectiveSetting(key).catch(() => null);
  const setting = toAppearanceSetting(effective?.value);
  if (!setting) return;
  const store = await cookies();
  store.set(APPEARANCE_COOKIE, serializeAppearanceSetting(setting), appearanceCookieOptions);
}

export async function updateCurrentUserSetting(key: string, payload: { value: unknown }) {
  const result = await api.updateCurrentUserSetting(key, payload);
  await syncAppearanceCookieIfNeeded(key);
  return result;
}

export async function updateSystemSetting(key: string, payload: { value: unknown }) {
  const result = await api.updateSystemSetting(key, payload);
  await syncAppearanceCookieIfNeeded(key);
  return result;
}

export type {
  EffectiveSettingResponse,
  SettingResponse,
  SettingValueRequest,
} from "@workspace/domains-auth/infrastructure";
