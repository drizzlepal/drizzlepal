import type { AdminResource, AuthResourceType } from "@workspace/domains-auth/domain";

export const RESOURCE_TYPES: AuthResourceType[] = ["API", "MENU", "PAGE", "BUTTON"];

export const TYPE_LABELS: Record<AuthResourceType, string> = {
  API: "API",
  MENU: "菜单",
  PAGE: "页面",
  BUTTON: "按钮",
};

export interface ResourceFormState {
  id: string;
  type: AuthResourceType;
  name: string;
  tagId: string;
}

export const EMPTY_FORM: ResourceFormState = {
  id: "",
  type: "API",
  name: "",
  tagId: "",
};

export function toFormState(resource: AdminResource): ResourceFormState {
  return {
    id: resource.id,
    type: resource.type,
    name: resource.name,
    tagId: resource.tagId ?? "",
  };
}
