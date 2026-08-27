import type { Organization, OrganizationStatus } from "@workspace/domains-auth/domain";

export const ORGANIZATION_STATUSES: OrganizationStatus[] = ["ACTIVE", "INACTIVE"];

export const STATUS_LABELS: Record<OrganizationStatus, string> = {
  ACTIVE: "启用",
  INACTIVE: "停用",
};

export interface OrganizationFormState {
  id: string;
  name: string;
  parentId: string;
  sort: string;
  status: OrganizationStatus;
  description: string;
  tagIds: string[];
}

export const ROOT_VALUE = "__root__";

export const EMPTY_FORM: OrganizationFormState = {
  id: "",
  name: "",
  parentId: ROOT_VALUE,
  sort: "0",
  status: "ACTIVE",
  description: "",
  tagIds: [],
};

export function toFormState(organization: Organization): OrganizationFormState {
  return {
    id: organization.id,
    name: organization.name,
    parentId: organization.parentId ?? ROOT_VALUE,
    sort: String(organization.sort ?? 0),
    status: organization.status,
    description: organization.description ?? "",
    tagIds: organization.tagIds ?? [],
  };
}
