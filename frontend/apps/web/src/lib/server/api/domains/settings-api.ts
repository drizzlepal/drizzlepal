import { cookies } from "next/headers";

import { createSettingsApi } from "@workspace/domains-auth/infrastructure";

import { serverFetch } from "../../http/fetch";
import { toAppearanceSetting } from "../../../models/appearance";
import {
  APPEARANCE_COOKIE,
  APPEARANCE_SETTING_KEY,
  appearanceCookieOptions,
  serializeAppearanceSetting,
} from "../../session/appearance-session";

const api = createSettingsApi(serverFetch);

export const fetchAllSettings = api.fetchAllSettings;
export const fetchSettingById = api.fetchSettingById;
export const fetchCurrentUserSetting = api.fetchCurrentUserSetting;
export const fetchSystemSetting = api.fetchSystemSetting;
export const fetchEffectiveSetting = api.fetchEffectiveSetting;
export const fetchAllEffectiveSettings = api.fetchAllEffectiveSettings;

async function syncAppearanceCookieIfNeeded(key: string) {
  if (key !== APPEARANCE_SETTING_KEY) return;
  const effective = await api.fetchEffectiveSetting(key).catch(() => null);
  const setting = toAppearanceSetting(effective?.value);
  if (!setting) return;
  const store = await cookies();
  store.set(APPEARANCE_COOKIE, serializeAppearanceSetting(setting), appearanceCookieOptions);
}

export async function updateCurrentUserSetting(key: string, value: unknown) {
  const result = await api.updateCurrentUserSetting(key, value);
  await syncAppearanceCookieIfNeeded(key);
  return result;
}

export async function fetchUserSettingForUser(userId: string, key: string) {
  return api.fetchUserSetting(userId, key);
}

export async function updateUserSettingForUser(userId: string, key: string, value: unknown) {
  return api.updateUserSetting(userId, key, value);
}

export async function updateSystemSetting(key: string, value: unknown) {
  const result = await api.updateSystemSetting(key, value);
  await syncAppearanceCookieIfNeeded(key);
  return result;
}

export async function createSetting(payload: {
  code: string;
  name: string;
  description?: string | null;
  settingType: string;
  options?: string | null;
  placeholder?: string | null;
  required?: boolean;
  sort?: number;
}) {
  return api.createSetting(payload as any);
}

export async function updateSetting(id: string, payload: {
  name?: string;
  description?: string | null;
  options?: string | null;
  placeholder?: string | null;
  required?: boolean;
  sort?: number;
}) {
  return api.updateSetting(id, payload);
}

export async function deleteSetting(id: string) {
  return api.deleteSetting(id);
}

export async function updateSettingTags(id: string, tagIds: string[]) {
  return api.updateSettingTags(id, { tagIds });
}

export type {
  CreateSettingPayload,
  EffectiveSettingEntry,
  SettingDef,
  SettingType,
  SettingValueEntry,
  UpdateSettingPayload,
  UpdateSettingTagsPayload,
} from "@workspace/domains-auth/infrastructure";
