// Audit API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-audit/infrastructure) to the Next.js server
// transport (serverFetch).

"use server";

import { createAuditApi } from "@workspace/domains-audit/infrastructure";

import { serverFetch } from "./server/fetch";

const api = createAuditApi(serverFetch);

export const fetchOperationLogs = api.fetchOperationLogs;
export const fetchOperationLogDetail = api.fetchOperationLogDetail;
export const fetchAuthAuditLogs = api.fetchAuthAuditLogs;
export const fetchRuntimeLogs = api.fetchRuntimeLogs;
export const fetchAuditTrace = api.fetchAuditTrace;
export const fetchAuditStats = api.fetchAuditStats;
export const fetchAuditRegionStats = api.fetchAuditRegionStats;
export const fetchRegionIpStats = api.fetchRegionIpStats;
