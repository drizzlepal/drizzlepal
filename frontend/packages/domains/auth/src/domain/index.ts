// Auth domain entities, enums and constants - match backend domains/auth.
// Pure domain layer: no framework, no transport, no runtime dependencies.

export type UserStatus = "ACTIVE" | "INACTIVE" | "LOCKED" | "DELETED";
export type RoleStatus = "ACTIVE" | "INACTIVE" | "DELETED";
export type AuthResourceType = "API" | "MENU" | "PAGE" | "BUTTON";
export type OrganizationStatus = "ACTIVE" | "INACTIVE";

export interface AdminUser {
  id: string;
  username: string;
  email?: string | null;
  mobile?: string | null;
  status: UserStatus;
  roleIds: string[];
  builtIn: boolean;
}

export interface AdminRole {
  id: string;
  name: string;
  status: RoleStatus;
  permissionIds: string[];
  builtIn: boolean;
}

export interface AdminPermission {
  id: string;
  name: string;
  resourceIds: string[];
  builtIn: boolean;
}

export interface AdminResource {
  id: string;
  type: AuthResourceType;
  name: string;
  builtIn: boolean;
  tagId?: string | null;
}

export interface AuthToken {
  userId: string;
  sessionId: string;
  accessToken: string;
  accessTokenExpiresAt?: string;
  refreshToken: string;
  refreshTokenExpiresAt?: string;
}

/**
 * 加密密码载荷：RSA-OAEP-SHA256 加密的 CEK + AES-GCM 加密的密码
 * 与后端 EncryptedPasswordRequest 对应
 */
export interface EncryptedPasswordPayload {
  encryptedKey: string; // RSA-OAEP 加密的 CEK (Base64)
  iv: string; // AES-GCM IV, 12 bytes (Base64)
  ciphertext: string; // 密文 (Base64)
  tag: string; // GCM 认证标签 (Base64)
}

export interface LoginParams {
  identifier: string;
  password: string;
  deviceType?: string;
  deviceId?: string;
}

/** 匿名访客用户 ID（后端 users.id = anonymous.user，不可登录，仅参与 RBAC）。 */
export const ANONYMOUS_USER_ID = "anonymous.user";

export interface AuthUser {
  userId: string;
  username: string;
  roleIds?: string[];
  permissionIds?: string[];
  resourceIds?: string[];
  /** 是否为未登录的匿名访客（权限仍按「匿名访客」角色解析）。 */
  anonymous?: boolean;
}

/**
 * GET /api/auth/info 返回的用户认证信息（角色/权限/动作级资源码），
 * 供菜单（menu.*）与按钮（button.*）级别的权限控制使用。
 */
export interface SessionAuthInfo {
  userId: string;
  username: string;
  sessionId?: string;
  roleIds?: string[];
  permissionIds?: string[];
  resourceIds?: string[];
}

export interface Organization {
  id: string;
  name: string;
  parentId?: string | null;
  sort: number;
  status: OrganizationStatus;
  description?: string | null;
  tagIds?: string[];
  createdBy?: string;
  updatedBy?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface OrganizationTreeNode extends Organization {
  children: OrganizationTreeNode[];
}

export const ORGANIZATION_STATUSES: OrganizationStatus[] = ["ACTIVE", "INACTIVE"];

export const ORGANIZATION_STATUS_LABELS: Record<OrganizationStatus, string> = {
  ACTIVE: "启用",
  INACTIVE: "停用",
};

export type DataPermissionScopeType =
  | "ALL"
  | "SELF"
  | "TAG_CATEGORY_ID_WHITELIST"
  | "TAG_CATEGORY_ID_BLACKLIST"
  | "TAG_ID_WHITELIST"
  | "TAG_ID_BLACKLIST"
  | "ORGANIZATION_ID_WHITELIST"
  | "ORGANIZATION_ID_BLACKLIST"
  | "OWNER_ID_WHITELIST"
  | "OWNER_ID_BLACKLIST"
  | "RESOURCE_TYPE_WHITELIST"
  | "RESOURCE_TYPE_BLACKLIST";

export interface DataPermissionPolicy {
  id: string;
  roleId: string;
  resourceId: string;
  scopeType: DataPermissionScopeType;
  scopeValues?: string[];
  createdBy?: string;
  updatedBy?: string;
  createdAt?: string;
  updatedAt?: string;
}

export const DATA_PERMISSION_SCOPE_TYPES: DataPermissionScopeType[] = [
  "ALL",
  "SELF",
  "TAG_CATEGORY_ID_WHITELIST",
  "TAG_CATEGORY_ID_BLACKLIST",
  "TAG_ID_WHITELIST",
  "TAG_ID_BLACKLIST",
  "ORGANIZATION_ID_WHITELIST",
  "ORGANIZATION_ID_BLACKLIST",
  "OWNER_ID_WHITELIST",
  "OWNER_ID_BLACKLIST",
  "RESOURCE_TYPE_WHITELIST",
  "RESOURCE_TYPE_BLACKLIST",
];

export const DATA_PERMISSION_SCOPE_TYPE_LABELS: Record<DataPermissionScopeType, string> = {
  ALL: "全部",
  SELF: "仅本人",
  TAG_CATEGORY_ID_WHITELIST: "标签分类白名单",
  TAG_CATEGORY_ID_BLACKLIST: "标签分类黑名单",
  TAG_ID_WHITELIST: "标签白名单",
  TAG_ID_BLACKLIST: "标签黑名单",
  ORGANIZATION_ID_WHITELIST: "组织白名单",
  ORGANIZATION_ID_BLACKLIST: "组织黑名单",
  OWNER_ID_WHITELIST: "所有者白名单",
  OWNER_ID_BLACKLIST: "所有者黑名单",
  RESOURCE_TYPE_WHITELIST: "资源类型白名单",
  RESOURCE_TYPE_BLACKLIST: "资源类型黑名单",
};

export type SettingScopeType = "SYSTEM" | "USER";

export type SettingType = "STRING" | "NUMBER" | "BOOLEAN" | "COLOR" | "SELECT" | "JSON";

export interface SettingDef {
  id: string;
  code: string;
  name: string;
  description?: string | null;
  settingType: SettingType;
  options?: string | null;
  placeholder?: string | null;
  required: boolean;
  sort: number;
  tagIds: string[];
  createdBy?: string;
  updatedBy?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface SettingValueEntry {
  key: string;
  scopeType?: SettingScopeType;
  scopeId?: string;
  value?: unknown;
  createdBy?: string;
  updatedBy?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface EffectiveSettingEntry {
  key: string;
  value?: unknown;
}

export interface CreateSettingPayload {
  code: string;
  name: string;
  description?: string | null;
  settingType: SettingType;
  options?: string | null;
  placeholder?: string | null;
  required?: boolean;
  sort?: number;
}

export interface UpdateSettingPayload {
  name?: string;
  description?: string | null;
  options?: string | null;
  placeholder?: string | null;
  required?: boolean;
  sort?: number;
}

export interface UpdateSettingTagsPayload {
  tagIds: string[];
}

// ============ System data backups ============

/** 系统数据备份记录（/api/admin/system-backups）。 */
export interface SystemBackupRecord {
  id: string;
  /** backup-20261016-001500.zip */
  fileName: string;
  /** 字节数 */
  fileSize: number;
  tableCount: number;
  rowCount: number;
  /** 备份包含的对象存储条目数 */
  objectCount: number;
  /** 对象内容总字节数 */
  objectBytes: number;
  createdAt: string;
}

/** 下载接口返回的预签名地址。 */
export interface SystemBackupDownloadInfo {
  url: string;
  fileName: string;
}

/** 导入备份后的执行结果。 */
export interface SystemBackupImportResult {
  tableCount: number;
  statementCount: number;
  /** 恢复的对象存储条目数 */
  objectCount: number;
  durationMs: number;
}
