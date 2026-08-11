import type { AdminResource, AuthResourceType } from "@/lib/models";

export const RESOURCE_TYPES: AuthResourceType[] = ["API", "MENU"];

export const TYPE_LABELS: Record<AuthResourceType, string> = {
  API: "API",
  MENU: "菜单",
};

export interface ResourceFormState {
  id: string;
  type: AuthResourceType;
  name: string;
}

export const EMPTY_FORM: ResourceFormState = {
  id: "",
  type: "API",
  name: "",
};

export function toFormState(resource: AdminResource): ResourceFormState {
  return {
    id: resource.id,
    type: resource.type,
    name: resource.name,
  };
}
