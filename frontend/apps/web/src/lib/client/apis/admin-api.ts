// Admin API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-auth/infrastructure) to the Next.js server
// transport (serverFetch), routed through the centralized Server Action
// error middleware.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/admin-api")>("admin");

export const fetchUsers = api.fetchUsers;
export const createUser = api.createUser;
export const updateUser = api.updateUser;
export const deleteUser = api.deleteUser;
export const activateUser = api.activateUser;
export const deactivateUser = api.deactivateUser;
export const lockUser = api.lockUser;
export const unlockUser = api.unlockUser;
export const fetchRoles = api.fetchRoles;
export const fetchAllRoles = api.fetchAllRoles;
export const createRole = api.createRole;
export const updateRole = api.updateRole;
export const deleteRole = api.deleteRole;
export const activateRole = api.activateRole;
export const deactivateRole = api.deactivateRole;
export const fetchPermissions = api.fetchPermissions;
export const fetchAllPermissions = api.fetchAllPermissions;
export const createPermission = api.createPermission;
export const updatePermission = api.updatePermission;
export const deletePermission = api.deletePermission;
export const fetchResources = api.fetchResources;
export const fetchAllResources = api.fetchAllResources;
export const createResource = api.createResource;
export const updateResource = api.updateResource;
export const deleteResource = api.deleteResource;
export const fetchOrganizations = api.fetchOrganizations;
export const fetchOrganizationTree = api.fetchOrganizationTree;
export const createOrganization = api.createOrganization;
export const updateOrganization = api.updateOrganization;
export const deleteOrganization = api.deleteOrganization;
export const activateOrganization = api.activateOrganization;
export const deactivateOrganization = api.deactivateOrganization;

export type { PageResult } from "@workspace/domains-common/domain";

export type {
  AdminPermission,
  AdminResource,
  AdminRole,
  AdminUser,
  Organization,
} from "@workspace/domains-auth/domain";

export type {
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
} from "@workspace/domains-auth/application";
