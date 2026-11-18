// Auth infrastructure - settings management request definitions.

import type { ApiRequest } from "@workspace/commons/transport";

import type {
  CreateSettingPayload,
  EffectiveSettingEntry,
  SettingDef,
  SettingValueEntry,
  UpdateSettingPayload,
  UpdateSettingTagsPayload,
} from "../domain";

export function createSettingsApi(request: ApiRequest) {
  return {
    // Admin setting CRUD
    fetchAllSettings: () =>
      request<SettingDef[]>(`/api/admin/settings`),

    fetchSettingById: (id: string) =>
      request<SettingDef>(`/api/admin/settings/${id}`),

    createSetting: (payload: CreateSettingPayload) =>
      request<SettingDef>(`/api/admin/settings`, {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateSetting: (id: string, payload: UpdateSettingPayload) =>
      request<SettingDef>(`/api/admin/settings/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteSetting: (id: string) =>
      request<void>(`/api/admin/settings/${id}`, { method: "DELETE" }),

    fetchSettingTags: (id: string) =>
      request<string[]>(`/api/admin/settings/${id}/tags`),

    updateSettingTags: (id: string, payload: UpdateSettingTagsPayload) =>
      request<void>(`/api/admin/settings/${id}/tags`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    // User settings
    fetchCurrentUserSetting: (key: string) =>
      request<SettingValueEntry>(`/api/users/me/settings/${key}`),

    updateCurrentUserSetting: (key: string, value: unknown) =>
      request<SettingValueEntry>(`/api/users/me/settings/${key}`, {
        method: "PUT",
        body: JSON.stringify({ value }),
      }),

    // System settings
    fetchSystemSetting: (key: string) =>
      request<SettingValueEntry>(`/admin/system-settings/${key}`),

    updateSystemSetting: (key: string, value: unknown) =>
      request<SettingValueEntry>(`/admin/system-settings/${key}`, {
        method: "PUT",
        body: JSON.stringify({ value }),
      }),

    // 指定用户的个人级设置（用户管理页维护，如登录 IP 白名单）
    fetchUserSetting: (userId: string, key: string) =>
      request<SettingValueEntry>(`/admin/user-settings/${userId}/${key}`),

    updateUserSetting: (userId: string, key: string, value: unknown) =>
      request<SettingValueEntry>(`/admin/user-settings/${userId}/${key}`, {
        method: "PUT",
        body: JSON.stringify({ value }),
      }),

    // Effective settings (merged)
    fetchEffectiveSetting: (key: string) =>
      request<EffectiveSettingEntry>(`/api/settings/${key}/effective`),

    fetchAllEffectiveSettings: () =>
      request<Record<string, unknown>>(`/api/settings/effective`),
  };
}
