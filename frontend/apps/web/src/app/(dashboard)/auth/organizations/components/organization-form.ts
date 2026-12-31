import type { Organization } from "@workspace/domains-auth/domain";

export interface OrganizationFormState {
  id: string;
  name: string;
  parentId: string;
  sort: string;
  description: string;
  tagIds: string[];
}

export const ROOT_VALUE = "__root__";

export const EMPTY_FORM: OrganizationFormState = {
  id: "",
  name: "",
  parentId: ROOT_VALUE,
  sort: "0",
  description: "",
  tagIds: [],
};

export function toFormState(organization: Organization): OrganizationFormState {
  return {
    id: organization.id,
    name: organization.name,
    parentId: organization.parentId ?? ROOT_VALUE,
    sort: String(organization.sort ?? 0),
    description: organization.description ?? "",
    tagIds: organization.tagIds ?? [],
  };
}