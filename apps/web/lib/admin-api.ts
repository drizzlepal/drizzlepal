// Admin API module - user / role / permission / resource management
// Backend: backend/domains/auth .../controller/admin/*.java
//
// "use server": these functions run on the Next.js server, attach the access
// token from the httpOnly session cookie and call the backend gateway.

"use server";

import type {
  AdminPermission,
  AdminResource,
  AdminRole,
  AdminUser,
  PageResult,
  AuthResourceType,
  UserStatus,
  RoleStatus,
} from "./models";
import { serverFetch, toQueryString } from "./server/fetch";

export type {
  AdminPermission,
  AdminResource,
  AdminRole,
  AdminUser,
  PageResult,
};

export interface PageQuery {
  page?: number;
  size?: number;
  keyword?: string;
}

function pageParams(query?: PageQuery) {
  return {
    page: query?.page ?? 1,
    size: query?.size ?? 20,
    ...(query?.keyword ? { keyword: query.keyword } : {}),
  };
}

// ============ Users API ============

export async function fetchUsers(query?: PageQuery): Promise<PageResult<AdminUser>> {
  return serverFetch<PageResult<AdminUser>>(`/admin/users${toQueryString(pageParams(query))}`);
}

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
  status?: UserStatus;
  roleIds?: string[];
}

export async function createUser(payload: CreateUserPayload): Promise<AdminUser> {
  return serverFetch<AdminUser>("/admin/users", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updateUser(
  id: string,
  payload: UpdateUserPayload,
): Promise<AdminUser> {
  return serverFetch<AdminUser>(`/admin/users/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export async function deleteUser(id: string): Promise<void> {
  await serverFetch<void>(`/admin/users/${id}`, { method: "DELETE" });
}

// ============ Roles API ============

export async function fetchRoles(query?: PageQuery): Promise<PageResult<AdminRole>> {
  return serverFetch<PageResult<AdminRole>>(`/admin/roles${toQueryString(pageParams(query))}`);
}

export async function fetchAllRoles(): Promise<AdminRole[]> {
  return serverFetch<AdminRole[]>("/admin/roles/all");
}

export interface CreateRolePayload {
  id: string;
  name: string;
  status?: RoleStatus;
  permissionIds?: string[];
}

export interface UpdateRolePayload {
  name?: string;
  status?: RoleStatus;
  permissionIds?: string[];
}

export async function createRole(payload: CreateRolePayload): Promise<AdminRole> {
  return serverFetch<AdminRole>("/admin/roles", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updateRole(
  id: string,
  payload: UpdateRolePayload,
): Promise<AdminRole> {
  return serverFetch<AdminRole>(`/admin/roles/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export async function deleteRole(id: string): Promise<void> {
  await serverFetch<void>(`/admin/roles/${id}`, { method: "DELETE" });
}

// ============ Permissions API ============

export async function fetchPermissions(
  query?: PageQuery,
): Promise<PageResult<AdminPermission>> {
  return serverFetch<PageResult<AdminPermission>>(
    `/admin/permissions${toQueryString(pageParams(query))}`,
  );
}

export async function fetchAllPermissions(): Promise<AdminPermission[]> {
  return serverFetch<AdminPermission[]>("/admin/permissions/all");
}

export interface CreatePermissionPayload {
  id: string;
  name: string;
  resourceIds?: string[];
}

export interface UpdatePermissionPayload {
  name?: string;
  resourceIds?: string[];
}

export async function createPermission(
  payload: CreatePermissionPayload,
): Promise<AdminPermission> {
  return serverFetch<AdminPermission>("/admin/permissions", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updatePermission(
  id: string,
  payload: UpdatePermissionPayload,
): Promise<AdminPermission> {
  return serverFetch<AdminPermission>(`/admin/permissions/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export async function deletePermission(id: string): Promise<void> {
  await serverFetch<void>(`/admin/permissions/${id}`, { method: "DELETE" });
}

// ============ Resources API ============

export async function fetchResources(
  query?: PageQuery,
): Promise<PageResult<AdminResource>> {
  return serverFetch<PageResult<AdminResource>>(
    `/admin/resources${toQueryString(pageParams(query))}`,
  );
}

export async function fetchAllResources(): Promise<AdminResource[]> {
  return serverFetch<AdminResource[]>("/admin/resources/all");
}

export interface CreateResourcePayload {
  id: string;
  type: AuthResourceType;
  name: string;
}

export interface UpdateResourcePayload {
  type?: AuthResourceType;
  name?: string;
}

export async function createResource(
  payload: CreateResourcePayload,
): Promise<AdminResource> {
  return serverFetch<AdminResource>("/admin/resources", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updateResource(
  id: string,
  payload: UpdateResourcePayload,
): Promise<AdminResource> {
  return serverFetch<AdminResource>(`/admin/resources/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export async function deleteResource(id: string): Promise<void> {
  await serverFetch<void>(`/admin/resources/${id}`, { method: "DELETE" });
}
