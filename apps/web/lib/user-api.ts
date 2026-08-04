// User, Role, Permission API module

import type {
  User,
  UserWithRole,
  UserFilter,
  UserListResponse,
  Role,
  RoleFilter,
  RoleListResponse,
  Permission,
  Resource,
  ResourceFilter,
  ResourceListResponse,
} from "./models";
import { axiosClient } from "./client";

export type {
  User,
  UserWithRole,
  UserFilter,
  UserListResponse,
  Role,
  RoleFilter,
  RoleListResponse,
  Permission,
  Resource,
  ResourceFilter,
  ResourceListResponse,
};

// ============ Permissions API ============

export async function fetchPermissions(): Promise<Permission[]> {
  const response = await axiosClient.get<Permission[]>("/permissions");
  return response.data;
}

export async function createPermission(
  permission: Omit<Permission, "id">,
): Promise<Permission> {
  const response = await axiosClient.post<Permission>("/permissions", permission);
  return response.data;
}

export async function updatePermission(
  id: string,
  updates: Partial<Omit<Permission, "id">>,
): Promise<Permission> {
  const response = await axiosClient.patch<Permission>(
    `/permissions/${id}`,
    updates,
  );
  return response.data;
}

export async function deletePermission(id: string): Promise<void> {
  await axiosClient.delete(`/permissions/${id}`);
}

// ============ Roles API ============

export async function fetchRoles(
  filter?: RoleFilter,
): Promise<RoleListResponse> {
  const response = await axiosClient.get<RoleListResponse>("/roles", {
    params: filter,
  });
  return response.data;
}

export async function getRoleById(id: string): Promise<Role> {
  const response = await axiosClient.get<Role>(`/roles/${id}`);
  return response.data;
}

export async function createRole(
  role: Omit<Role, "id" | "createdAt" | "updatedAt">,
): Promise<Role> {
  const response = await axiosClient.post<Role>("/roles", role);
  return response.data;
}

export async function updateRole(
  id: string,
  updates: Partial<Omit<Role, "id" | "createdAt" | "updatedAt">>,
): Promise<Role> {
  const response = await axiosClient.patch<Role>(`/roles/${id}`, updates);
  return response.data;
}

export async function deleteRole(id: string): Promise<void> {
  await axiosClient.delete(`/roles/${id}`);
}

// ============ Users API ============

export async function fetchUsers(
  filter?: UserFilter,
): Promise<UserListResponse> {
  const response = await axiosClient.get<UserListResponse>("/users", {
    params: filter,
  });
  return response.data;
}

export async function createUser(
  user: Omit<User, "id" | "createdAt" | "updatedAt">,
): Promise<User> {
  const response = await axiosClient.post<User>("/users", user);
  return response.data;
}

export async function updateUser(
  id: string,
  updates: Partial<Omit<User, "id" | "createdAt" | "updatedAt">>,
): Promise<User> {
  const response = await axiosClient.patch<User>(`/users/${id}`, updates);
  return response.data;
}

export async function deleteUser(id: string): Promise<void> {
  await axiosClient.delete(`/users/${id}`);
}

export async function authenticateUser(
  username: string,
  password: string,
): Promise<UserWithRole> {
  const response = await axiosClient.post<UserWithRole>("/auth/login", {
    username,
    password,
  });
  return response.data;
}
