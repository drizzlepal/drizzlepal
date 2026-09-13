// Auth infrastructure - HTTP request definitions for the admin (user / role /
// permission / resource / organization) endpoints. Transport-agnostic: the
// concrete transport is injected by the app shell. Backend: domains/auth
// controller/admin/*.

import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type { PageResult } from "@workspace/domains-common/domain";
import type {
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
} from "../domain";
import type {
  CreateOrganizationPayload,
  CreatePermissionPayload,
  CreateResourcePayload,
  CreateRolePayload,
  CreateUserPayload,
  PageQuery,
  UpdateOrganizationPayload,
  UpdatePermissionPayload,
  UpdateResourcePayload,
  UpdateRolePayload,
  UpdateUserPayload,
} from "../application";

function pageParams(query?: PageQuery) {
  return {
    page: query?.page ?? 1,
    size: query?.size ?? 20,
    ...(query?.keyword ? { keyword: query.keyword } : {}),
  };
}

export function createAdminApi(request: ApiRequest) {
  return {
    // ============ Users API ============

    fetchUsers: (query?: PageQuery) =>
      request<PageResult<AdminUser>>(`/admin/users${toQueryString(pageParams(query))}`),

    createUser: (payload: CreateUserPayload) =>
      request<AdminUser>("/admin/users", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateUser: (id: string, payload: UpdateUserPayload) =>
      request<AdminUser>(`/admin/users/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteUser: async (id: string) => {
      await request<void>(`/admin/users/${id}`, { method: "DELETE" });
    },

    activateUser: (id: string) =>
      request<AdminUser>(`/admin/users/${id}/activate`, {
        method: "POST",
      }),

    deactivateUser: (id: string) =>
      request<AdminUser>(`/admin/users/${id}/deactivate`, {
        method: "POST",
      }),

    lockUser: (id: string) =>
      request<AdminUser>(`/admin/users/${id}/lock`, {
        method: "POST",
      }),

    unlockUser: (id: string) =>
      request<AdminUser>(`/admin/users/${id}/unlock`, {
        method: "POST",
      }),

    // ============ Roles API ============

    fetchRoles: (query?: PageQuery) =>
      request<PageResult<AdminRole>>(`/admin/roles${toQueryString(pageParams(query))}`),

    fetchAllRoles: () => request<AdminRole[]>("/admin/roles/all"),

    createRole: (payload: CreateRolePayload) =>
      request<AdminRole>("/admin/roles", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateRole: (id: string, payload: UpdateRolePayload) =>
      request<AdminRole>(`/admin/roles/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteRole: async (id: string) => {
      await request<void>(`/admin/roles/${id}`, { method: "DELETE" });
    },

    activateRole: (id: string) =>
      request<AdminRole>(`/admin/roles/${id}/activate`, {
        method: "POST",
      }),

    deactivateRole: (id: string) =>
      request<AdminRole>(`/admin/roles/${id}/deactivate`, {
        method: "POST",
      }),

    // ============ Permissions API ============

    fetchPermissions: (query?: PageQuery) =>
      request<PageResult<AdminPermission>>(
        `/admin/permissions${toQueryString(pageParams(query))}`,
      ),

    fetchAllPermissions: () => request<AdminPermission[]>("/admin/permissions/all"),

    createPermission: (payload: CreatePermissionPayload) =>
      request<AdminPermission>("/admin/permissions", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updatePermission: (id: string, payload: UpdatePermissionPayload) =>
      request<AdminPermission>(`/admin/permissions/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deletePermission: async (id: string) => {
      await request<void>(`/admin/permissions/${id}`, { method: "DELETE" });
    },

    // ============ Resources API ============

    fetchResources: (query?: PageQuery) =>
      request<PageResult<AdminResource>>(
        `/admin/resources${toQueryString(pageParams(query))}`,
      ),

    fetchAllResources: () => request<AdminResource[]>("/admin/resources/all"),

    createResource: (payload: CreateResourcePayload) =>
      request<AdminResource>("/admin/resources", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateResource: (id: string, payload: UpdateResourcePayload) =>
      request<AdminResource>(`/admin/resources/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteResource: async (id: string) => {
      await request<void>(`/admin/resources/${id}`, { method: "DELETE" });
    },

    // ============ Organizations API ============

    fetchOrganizations: (query?: PageQuery) =>
      request<PageResult<Organization>>(
        `/admin/organizations${toQueryString(pageParams(query))}`,
      ),

    fetchOrganizationTree: () =>
      request<OrganizationTreeNode[]>("/admin/organizations/tree"),

    createOrganization: (payload: CreateOrganizationPayload) =>
      request<Organization>("/admin/organizations", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateOrganization: (id: string, payload: UpdateOrganizationPayload) =>
      request<Organization>(`/admin/organizations/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteOrganization: async (id: string) => {
      await request<void>(`/admin/organizations/${id}`, { method: "DELETE" });
    },

    activateOrganization: (id: string) =>
      request<Organization>(`/admin/organizations/${id}/activate`, {
        method: "POST",
      }),

    deactivateOrganization: (id: string) =>
      request<Organization>(`/admin/organizations/${id}/deactivate`, {
        method: "POST",
      }),
  };
}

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
};
