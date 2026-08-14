import type { AdminPermission } from "@workspace/domains-auth/domain";

export interface PermissionFormState {
  id: string;
  name: string;
  resourceIds: string[];
}

export const EMPTY_FORM: PermissionFormState = {
  id: "",
  name: "",
  resourceIds: [],
};

export function toFormState(permission: AdminPermission): PermissionFormState {
  return {
    id: permission.id,
    name: permission.name,
    resourceIds: permission.resourceIds ?? [],
  };
}
