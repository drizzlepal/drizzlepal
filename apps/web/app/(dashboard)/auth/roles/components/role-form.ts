import type { AdminRole } from "@workspace/domains-auth/domain";

export interface RoleFormState {
  id: string;
  name: string;
  permissionIds: string[];
}

export const EMPTY_FORM: RoleFormState = {
  id: "",
  name: "",
  permissionIds: [],
};

export function toFormState(role: AdminRole): RoleFormState {
  return {
    id: role.id,
    name: role.name,
    permissionIds: role.permissionIds ?? [],
  };
}