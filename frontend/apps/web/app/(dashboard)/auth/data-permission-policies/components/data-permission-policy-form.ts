import type { DataPermissionPolicy, DataPermissionScopeType } from "@workspace/domains-auth/domain";

export const ROOT_VALUE = "__root__";

export interface DataPermissionPolicyFormState {
  id: string;
  roleId: string;
  resourceId: string;
  scopeType: DataPermissionScopeType;
  scopeValuesText: string;
}

export const EMPTY_FORM: DataPermissionPolicyFormState = {
  id: "",
  roleId: "",
  resourceId: "",
  scopeType: "ALL",
  scopeValuesText: "",
};

export function toFormState(policy: DataPermissionPolicy): DataPermissionPolicyFormState {
  return {
    id: policy.id,
    roleId: policy.roleId,
    resourceId: policy.resourceId,
    scopeType: policy.scopeType,
    scopeValuesText: (policy.scopeValues ?? []).join("\n"),
  };
}

export function parseScopeValues(text: string): string[] | undefined {
  const values = text
    .split(/[\n,]/)
    .map((item) => item.trim())
    .filter(Boolean);
  return values.length > 0 ? Array.from(new Set(values)) : undefined;
}
