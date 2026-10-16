// Auth domain - infrastructure port exposed to the app shell.

export { createAdminApi } from "./admin-api";
export { createBackendSessionApi } from "./backend-session-api";
export { createDataPermissionApi } from "./data-permission-api";
export { createSettingsApi } from "./settings-api";
export { createSystemBackupApi } from "./system-backup-api";
export { AUTH_USER_KEY, getOrCreateDeviceId, login, logout, logoutAllSessions, refresh } from "./session-api";
export type {
  AuthToken,
  LoginParams,
  SessionUser,
} from "./backend-session-api";

export type {
  AdminPermission,
  AdminResource,
  AdminRole,
  AdminUser,
  AuthResourceType,
  Organization,
  OrganizationStatus,
  OrganizationTreeNode,
  RoleStatus,
  UserStatus,
} from "./admin-api";

export type {
  DataPermissionPolicy,
  DataPermissionPolicyCreatePayload,
  DataPermissionPolicyPageResponse,
  DataPermissionPolicyQuery,
  DataPermissionPolicyUpdatePayload,
} from "./data-permission-api";

export type {
  CreateSettingPayload,
  EffectiveSettingEntry,
  SettingDef,
  SettingType,
  SettingValueEntry,
  UpdateSettingPayload,
  UpdateSettingTagsPayload,
} from "../domain";

export type {
  SystemBackupDownloadInfo,
  SystemBackupImportResult,
  SystemBackupRecord,
} from "../domain";
