// Schedule API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-schedule/infrastructure) to the Next.js server
// transport (serverFetch), routed through the centralized Server Action error
// middleware.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/schedule-api")>("schedule");

export const fetchSchedulePage = api.fetchSchedulePage;
export const fetchScheduleTagTree = api.fetchScheduleTagTree;
export const deleteAdminSchedule = api.deleteAdminSchedule;
export const createSchedule = api.createSchedule;
export const updateSchedule = api.updateSchedule;

export type { Schedule, ScheduleTagTreeNode } from "@workspace/domains-schedule/domain";

export type {
  SchedulePageResponse,
  SchedulePayload,
  ScheduleQuery,
} from "@workspace/domains-schedule/application";
