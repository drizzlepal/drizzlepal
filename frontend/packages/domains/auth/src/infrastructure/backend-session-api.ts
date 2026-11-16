// Auth infrastructure - backend auth/session request definitions. These calls
// hit the real backend /api/auth/* endpoints and stay transport-agnostic so
// the app shell can bind Next.js server fetch, node fetch or any other
// transport implementation.

import type { ApiRequest } from "@workspace/commons/transport";

import type { SessionUser } from "../application";
import type { AuthToken, LoginParams, EncryptedPasswordPayload } from "../domain";

export function createBackendSessionApi(request: ApiRequest) {
  return {
    login: (params: LoginParams & { encryptedPassword?: EncryptedPasswordPayload }) =>
      request<AuthToken>("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({
          identifier: params.identifier,
          password: params.password,
          encryptedPassword: params.encryptedPassword,
          deviceType: params.deviceType || "WEB",
          deviceId: params.deviceId || undefined,
        }),
        token: null,
        allowUnauthorized: true,
      }),

    refresh: (refreshToken: string) =>
      request<AuthToken>("/api/auth/refresh", {
        method: "POST",
        body: JSON.stringify({ refreshToken }),
        token: null,
        allowUnauthorized: true,
      }),

    logout: (accessToken: string) =>
      request<void>("/api/auth/logout", {
        method: "POST",
        token: accessToken,
        allowUnauthorized: true,
      }),

    logoutAll: (accessToken: string) =>
      request<void>("/api/auth/logout-all", {
        method: "POST",
        token: accessToken,
        allowUnauthorized: true,
      }),
  };
}

export type { AuthToken, LoginParams, SessionUser };
