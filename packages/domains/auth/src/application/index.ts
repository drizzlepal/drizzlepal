// Auth application layer - command (CUD) and query (read model) DTOs that
// bound the auth domain to HTTP contracts. No transport calls here; the
// infrastructure layer turns these into requests.

import type {
  AuthResourceType,
  DataPermissionPolicy,
  DataPermissionScopeType,
  OrganizationStatus,
  RoleStatus,
  UserStatus,
} from "../domain";

export interface SessionUser {
  userId: string;
  username: string;
}

export interface PageQuery {
  page?: number;
  size?: number;
  keyword?: string;
}

// ============ User commands ============

export interface CreateUserPayload {
  id: string;
  username: string;
  password: string;
  email?: string | null;
  mobile?: string | null;
  status?: UserStatus;
  roleIds?: string[];
}

export interface UpdateUserPayload {
  email?: string | null;
  mobile?: string | null;
  status: UserStatus;
  roleIds?: string[];
}

// ============ Role commands ============

export interface CreateRolePayload {
  id: string;
  name: string;
  status?: RoleStatus;
  permissionIds?: string[];
}

export interface UpdateRolePayload {
  name: string;
  status?: RoleStatus;
  permissionIds?: string[];
}

// ============ Permission commands ============

export interface CreatePermissionPayload {
  id: string;
  name: string;
  resourceIds?: string[];
}

export interface UpdatePermissionPayload {
  name: string;
  resourceIds?: string[];
}

// ============ Resource commands ============

export interface CreateResourcePayload {
  id: string;
  type: AuthResourceType;
  name: string;
}

export interface UpdateResourcePayload {
  type: AuthResourceType;
  name: string;
}

// ============ Organization commands ============

export interface CreateOrganizationPayload {
  id: string;
  name: string;
  parentId?: string | null;
  sort?: number;
  status?: OrganizationStatus;
  description?: string | null;
  tagIds?: string[];
}

export interface UpdateOrganizationPayload {
  name: string;
  parentId?: string | null;
  sort?: number;
  status?: OrganizationStatus;
  description?: string | null;
  tagIds?: string[];
}

// ============ Data permission policies ============

export interface DataPermissionPolicyCreatePayload {
  id: string;
  roleId: string;
  resourceId: string;
  scopeType: DataPermissionScopeType;
  scopeValues?: string[];
}

export interface DataPermissionPolicyUpdatePayload {
  roleId: string;
  resourceId: string;
  scopeType: DataPermissionScopeType;
  scopeValues?: string[];
}

export interface DataPermissionPolicyQuery {
  page?: number;
  size?: number;
  roleId?: string;
  resourceId?: string;
}

export interface DataPermissionPolicyPageResponse {
  records: DataPermissionPolicy[];
  total: number;
  page: number;
  size: number;
}

export interface SettingValueRequest {
  value: unknown;
}
