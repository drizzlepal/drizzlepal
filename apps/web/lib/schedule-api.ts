// Schedule API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-schedule/infrastructure) to the Next.js
// server transport (serverFetch).

"use server";

import { createScheduleApi } from "@workspace/domains-schedule/infrastructure";
import { serverFetch } from "./server/fetch";

const api = createScheduleApi(serverFetch);

export const fetchSchedulePage = api.fetchSchedulePage;
export const fetchScheduleTagTree = api.fetchScheduleTagTree;
export const fetchScheduleById = api.fetchScheduleById;
export const deleteAdminSchedule = api.deleteAdminSchedule;
export const createSchedule = api.createSchedule;
export const updateSchedule = api.updateSchedule;
export const deleteSchedule = api.deleteSchedule;

export type { Schedule, ScheduleTagTreeNode } from "@workspace/domains-schedule/domain";

export type {
  SchedulePageResponse,
  SchedulePayload,
  ScheduleQuery,
} from "@workspace/domains-schedule/application";
