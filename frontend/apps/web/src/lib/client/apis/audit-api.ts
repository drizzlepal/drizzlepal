// Audit API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-audit/infrastructure) to the Next.js server
// transport (serverFetch), routed through the centralized Server Action
// error middleware.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/audit-api")>("audit");

export const fetchOperationLogs = api.fetchOperationLogs;
export const fetchOperationLogDetail = api.fetchOperationLogDetail;
export const fetchAuthAuditLogs = api.fetchAuthAuditLogs;
export const fetchRuntimeLogs = api.fetchRuntimeLogs;
export const fetchAuditTrace = api.fetchAuditTrace;
export const fetchAuditStats = api.fetchAuditStats;
export const fetchAuditRegionStats = api.fetchAuditRegionStats;
export const fetchRegionIpStats = api.fetchRegionIpStats;
