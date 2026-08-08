// Admin API module - user / role / permission / resource management
// Backend: backend/domains/auth .../controller/admin/*.java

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
import { axiosClient } from "./client";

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
  const response = await axiosClient.get<PageResult<AdminUser>>("/admin/users", {
    params: pageParams(query),
  });
  return response.data;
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
  const response = await axiosClient.post<AdminUser>("/admin/users", payload);
  return response.data;
}

export async function updateUser(
  id: string,
  payload: UpdateUserPayload,
): Promise<AdminUser> {
  const response = await axiosClient.put<AdminUser>(`/admin/users/${id}`, payload);
  return response.data;
}

export async function deleteUser(id: string): Promise<void> {
  await axiosClient.delete(`/admin/users/${id}`);
}

// ============ Roles API ============

export async function fetchRoles(query?: PageQuery): Promise<PageResult<AdminRole>> {
  const response = await axiosClient.get<PageResult<AdminRole>>("/admin/roles", {
    params: pageParams(query),
  });
  return response.data;
}

export async function fetchAllRoles(): Promise<AdminRole[]> {
  const response = await axiosClient.get<AdminRole[]>("/admin/roles/all");
  return response.data;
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
  const response = await axiosClient.post<AdminRole>("/admin/roles", payload);
  return response.data;
}

export async function updateRole(
  id: string,
  payload: UpdateRolePayload,
): Promise<AdminRole> {
  const response = await axiosClient.put<AdminRole>(`/admin/roles/${id}`, payload);
  return response.data;
}

export async function deleteRole(id: string): Promise<void> {
  await axiosClient.delete(`/admin/roles/${id}`);
}

// ============ Permissions API ============

export async function fetchPermissions(
  query?: PageQuery,
): Promise<PageResult<AdminPermission>> {
  const response = await axiosClient.get<PageResult<AdminPermission>>(
    "/admin/permissions",
    { params: pageParams(query) },
  );
  return response.data;
}

export async function fetchAllPermissions(): Promise<AdminPermission[]> {
  const response = await axiosClient.get<AdminPermission[]>("/admin/permissions/all");
  return response.data;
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
  const response = await axiosClient.post<AdminPermission>(
    "/admin/permissions",
    payload,
  );
  return response.data;
}

export async function updatePermission(
  id: string,
  payload: UpdatePermissionPayload,
): Promise<AdminPermission> {
  const response = await axiosClient.put<AdminPermission>(
    `/admin/permissions/${id}`,
    payload,
  );
  return response.data;
}

export async function deletePermission(id: string): Promise<void> {
  await axiosClient.delete(`/admin/permissions/${id}`);
}

// ============ Resources API ============

export async function fetchResources(
  query?: PageQuery,
): Promise<PageResult<AdminResource>> {
  const response = await axiosClient.get<PageResult<AdminResource>>(
    "/admin/resources",
    { params: pageParams(query) },
  );
  return response.data;
}

export async function fetchAllResources(): Promise<AdminResource[]> {
  const response = await axiosClient.get<AdminResource[]>("/admin/resources/all");
  return response.data;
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
  const response = await axiosClient.post<AdminResource>("/admin/resources", payload);
  return response.data;
}

export async function updateResource(
  id: string,
  payload: UpdateResourcePayload,
): Promise<AdminResource> {
  const response = await axiosClient.put<AdminResource>(
    `/admin/resources/${id}`,
    payload,
  );
  return response.data;
}

export async function deleteResource(id: string): Promise<void> {
  await axiosClient.delete(`/admin/resources/${id}`);
}
