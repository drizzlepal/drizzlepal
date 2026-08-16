// Session/auth API - browser-side login / refresh / logout through the
// frontend session routes (tokens stay in httpOnly cookies).

export {
  AUTH_USER_KEY,
  getOrCreateDeviceId,
  login,
  logout,
  logoutAllSessions,
  refresh,
} from "@workspace/domains-auth/infrastructure";
export type { SessionUser } from "@workspace/domains-auth/application";
