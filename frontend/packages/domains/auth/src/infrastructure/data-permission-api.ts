// Auth infrastructure - data permission policy endpoints. Backend: domains/auth
// controller/admin data-permission-policies.

import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type { DataPermissionPolicy } from "../domain";
import type {
  DataPermissionPolicyCreatePayload,
  DataPermissionPolicyPageResponse,
  DataPermissionPolicyQuery,
  DataPermissionPolicyUpdatePayload,
} from "../application";

function pageParams(query?: DataPermissionPolicyQuery) {
  return {
    page: query?.page ?? 1,
    size: query?.size ?? 20,
    ...(query?.roleId ? { roleId: query.roleId } : {}),
    ...(query?.resourceId ? { resourceId: query.resourceId } : {}),
  };
}

export function createDataPermissionApi(request: ApiRequest) {
  return {
    fetchDataPermissionPolicies: (query?: DataPermissionPolicyQuery) =>
      request<DataPermissionPolicyPageResponse>(
        `/admin/data-permission-policies${toQueryString(pageParams(query))}`,
      ),

    createDataPermissionPolicy: (payload: DataPermissionPolicyCreatePayload) =>
      request<DataPermissionPolicy>("/admin/data-permission-policies", {
        method: "POST",
        body: JSON.stringify(payload),
      }),

    updateDataPermissionPolicy: (
      id: string,
      payload: DataPermissionPolicyUpdatePayload,
    ) =>
      request<DataPermissionPolicy>(`/admin/data-permission-policies/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload),
      }),

    deleteDataPermissionPolicy: async (id: string) => {
      await request<void>(`/admin/data-permission-policies/${id}`, {
        method: "DELETE",
      });
    },
  };
}

export type {
  DataPermissionPolicy,
  DataPermissionPolicyCreatePayload,
  DataPermissionPolicyPageResponse,
  DataPermissionPolicyQuery,
  DataPermissionPolicyUpdatePayload,
};
