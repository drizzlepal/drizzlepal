// Auth infrastructure - user/system settings request definitions.

import type { ApiRequest } from "@workspace/commons/transport";

import type { SettingValueRequest } from "../application";
import type { EffectiveSettingResponse, SettingResponse } from "../domain";

export function createSettingsApi(request: ApiRequest) {
  return {
    fetchCurrentUserSetting: (key: string) =>
      request<SettingResponse>(`/api/users/me/settings/${key}`),

    updateCurrentUserSetting: (key: string, payload: SettingValueRequest) =>
      request<SettingResponse>(`/api/users/me/settings/${key}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    fetchSystemSetting: (key: string) =>
      request<SettingResponse>(`/admin/system-settings/${key}`),

    updateSystemSetting: (key: string, payload: SettingValueRequest) =>
      request<SettingResponse>(`/admin/system-settings/${key}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    fetchEffectiveSetting: (key: string) =>
      request<EffectiveSettingResponse>(`/api/settings/${key}/effective`),
  };
}

export type { EffectiveSettingResponse, SettingResponse, SettingValueRequest };
