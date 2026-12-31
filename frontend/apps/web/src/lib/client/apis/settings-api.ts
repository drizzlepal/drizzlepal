// Settings API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-auth/infrastructure) to the Next.js server
// transport (serverFetch), routed through the centralized Server Action error
// middleware.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/settings-api")>("settings");

export const fetchAllSettings = api.fetchAllSettings;
export const fetchSettingById = api.fetchSettingById;
export const fetchCurrentUserSetting = api.fetchCurrentUserSetting;
export const fetchSystemSetting = api.fetchSystemSetting;
export const fetchEffectiveSetting = api.fetchEffectiveSetting;
export const fetchAllEffectiveSettings = api.fetchAllEffectiveSettings;
export const updateCurrentUserSetting = api.updateCurrentUserSetting;
export const fetchUserSettingForUser = api.fetchUserSettingForUser;
export const updateUserSettingForUser = api.updateUserSettingForUser;
export const updateSystemSetting = api.updateSystemSetting;
export const createSetting = api.createSetting;
export const updateSetting = api.updateSetting;
export const deleteSetting = api.deleteSetting;
export const updateSettingTags = api.updateSettingTags;

export type {
  CreateSettingPayload,
  EffectiveSettingEntry,
  SettingDef,
  SettingType,
  SettingValueEntry,
  UpdateSettingPayload,
  UpdateSettingTagsPayload,
} from "@workspace/domains-auth/infrastructure";
