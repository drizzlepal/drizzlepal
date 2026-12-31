// Port API - composition root: binds port request definitions to the Next.js
// server transport, routed through the centralized Server Action error
// middleware.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/port-api")>("port");

export const fetchPorts = api.fetchPorts;
export const fetchPortById = api.fetchPortById;
export const createPort = api.createPort;
export const updatePort = api.updatePort;
export const deletePort = api.deletePort;
export const invokePort = api.invokePort;
export const fetchPortsByCategory = api.fetchPortsByCategory;

export type {
  Port,
  PortPageParams,
  PortPageResult,
  PortInvokeInput,
  PortInvokeResult,
} from "@workspace/domains-port/domain";
