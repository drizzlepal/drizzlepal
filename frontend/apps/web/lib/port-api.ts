"use server";

import { serverFetch } from "./server/fetch";
import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type {
  Port,
  PortPageParams,
  PortPageResult,
  PortInvokeInput,
  PortInvokeResult,
} from "@workspace/domains-port/domain/index.ts";

function createPortApi(request: ApiRequest) {
  return {
    pagePorts: (params?: PortPageParams) =>
      request<PortPageResult>(
        `/api/ports${toQueryString({
          page: params?.page ?? 1,
          size: params?.size ?? 20,
          ...(params?.keyword ? { keyword: params.keyword } : {}),
          ...(params?.type ? { type: params.type } : {}),
          ...(params?.category ? { category: params.category } : {}),
          ...(params?.enabled !== undefined ? { enabled: String(params.enabled) } : {}),
        })}`,
      ),
    getPortById: (id: string) => request<Port>(`/api/ports/${id}`),
    createPort: (port: Omit<Port, "id" | "createdAt" | "updatedAt" | "createdBy" | "updatedBy">) =>
      request<Port>("/api/ports", {
        method: "POST",
        body: JSON.stringify(port),
      }),
    updatePort: (id: string, port: Partial<Port>) =>
      request<Port>(`/api/ports/${id}`, {
        method: "PUT",
        body: JSON.stringify(port),
      }),
    deletePort: (id: string) =>
      request<void>(`/api/ports/${id}`, { method: "DELETE" }),
    invokePort: (id: string, input: Record<string, unknown>) =>
      request<PortInvokeResult>(`/api/ports/${id}/invoke`, {
        method: "POST",
        body: JSON.stringify({ input }),
      }),
    getPortsByCategory: (category: string) =>
      request<Port[]>(`/api/ports/category/${category}`),
  };
}

const api = createPortApi(serverFetch);

export const fetchPorts = api.pagePorts;
export const fetchPortById = api.getPortById;
export const createPort = api.createPort;
export const updatePort = api.updatePort;
export const deletePort = api.deletePort;
export const invokePort = api.invokePort;
export const fetchPortsByCategory = api.getPortsByCategory;

export type {
  Port,
  PortPageParams,
  PortPageResult,
  PortInvokeInput,
  PortInvokeResult,
} from "@workspace/domains-port/domain";