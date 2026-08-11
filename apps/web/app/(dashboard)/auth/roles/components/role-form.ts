import type { AdminRole, RoleStatus } from "@/lib/models";

export const ROLE_STATUSES: RoleStatus[] = ["ACTIVE", "INACTIVE", "DELETED"];

export interface RoleFormState {
  id: string;
  name: string;
  status: RoleStatus;
  permissionIds: string[];
}

export const EMPTY_FORM: RoleFormState = {
  id: "",
  name: "",
  status: "ACTIVE",
  permissionIds: [],
};

export function toFormState(role: AdminRole): RoleFormState {
  return {
    id: role.id,
    name: role.name,
    status: role.status,
    permissionIds: role.permissionIds ?? [],
  };
}
