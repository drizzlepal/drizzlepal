// Auth management models - match backend domains/auth admin + auth API contracts

export type UserStatus = "ACTIVE" | "INACTIVE" | "LOCKED" | "DELETED";
export type RoleStatus = "ACTIVE" | "INACTIVE" | "DELETED";
export type AuthResourceType = "API" | "MENU";
export type OrganizationStatus = "ACTIVE" | "INACTIVE";

export interface AdminUser {
  id: string;
  username: string;
  email?: string | null;
  mobile?: string | null;
  status: UserStatus;
  roleIds: string[];
}

export interface AdminRole {
  id: string;
  name: string;
  status: RoleStatus;
  permissionIds: string[];
}

export interface AdminPermission {
  id: string;
  name: string;
  resourceIds: string[];
}

export interface AdminResource {
  id: string;
  type: AuthResourceType;
  name: string;
}

export interface AdminOrganization {
  id: string;
  name: string;
  parentId?: string | null;
  sort: number;
  status: OrganizationStatus;
  description?: string | null;
}

export interface AdminOrganizationTreeNode extends AdminOrganization {
  children: AdminOrganizationTreeNode[];
}

export interface PageResult<T> {
  records: T[];
  total: number;
  page: number;
  size: number;
}

export interface AuthToken {
  userId: string;
  sessionId: string;
  accessToken: string;
  accessTokenExpiresAt?: string;
  refreshToken: string;
  refreshTokenExpiresAt?: string;
}

export interface LoginParams {
  identifier: string;
  password: string;
  deviceType?: string;
  deviceId?: string;
}

export interface AuthUser {
  userId: string;
  username: string;
  roleIds?: string[];
  permissionIds?: string[];
}
