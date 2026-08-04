// Export all models
export * from "./schedule.model";
export * from "./tag.model";
export * from "./resource.model";
export * from "./document.model";

// User, Role, Permission model types
export type PermissionAction = "view" | "create" | "edit" | "delete";
export type PermissionResource =
  | "users"
  | "roles"
  | "schedules"
  | "tags"
  | "categories";

export interface Permission {
  id: string;
  name: string;
  description: string;
  resource: PermissionResource;
  action: PermissionAction;
  resourceIds?: string[];
}

export interface Role {
  id: string;
  name: string;
  description: string;
  permissionIds: string[];
  createdAt: Date;
  updatedAt: Date;
}

export type RoleFilter = {
  keyword?: string;
  page?: number;
  pageSize?: number;
};

export interface RoleListResponse {
  data: Role[];
  total: number;
  page: number;
  pageSize: number;
}

export type UserStatus = "active" | "inactive" | "suspended";

export interface User {
  id: string;
  username: string;
  email: string;
  password: string;
  roleId: string;
  status: UserStatus;
  createdAt: Date;
  updatedAt: Date;
}

export interface UserWithRole extends User {
  roleName: string;
}

export type UserFilter = {
  keyword?: string;
  roleId?: string | "all";
  status?: string | "all";
  page?: number;
  pageSize?: number;
};

export interface UserListResponse {
  data: UserWithRole[];
  total: number;
  page: number;
  pageSize: number;
}
