// Data permission policy API - composition root: binds the transport-agnostic
// request definitions (@workspace/domains-auth/infrastructure) to the Next.js
// server transport.

"use server";

import { createDataPermissionApi } from "@workspace/domains-auth/infrastructure";
import { serverFetch } from "./server/fetch";

const api = createDataPermissionApi(serverFetch);

export const fetchDataPermissionPolicies = api.fetchDataPermissionPolicies;
export const createDataPermissionPolicy = api.createDataPermissionPolicy;
export const updateDataPermissionPolicy = api.updateDataPermissionPolicy;
export const deleteDataPermissionPolicy = api.deleteDataPermissionPolicy;

export type { DataPermissionPolicy } from "@workspace/domains-auth/domain";

export type {
  DataPermissionPolicyPageResponse,
  DataPermissionPolicyQuery,
} from "@workspace/domains-auth/application";
