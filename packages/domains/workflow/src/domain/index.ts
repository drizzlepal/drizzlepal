export type WorkflowNodeType = "AGENT" | "MANUAL" | "DELAY" | "HTTP";
export type WorkflowDefinitionStatus = "DRAFT" | "ENABLED" | "DISABLED";
export type WorkflowInstanceStatus = "RUNNING" | "BLOCKED" | "SUCCEEDED" | "FAILED" | "CANCELLED";
export type WorkflowNodeStatus = "PENDING" | "RUNNING" | "BLOCKED" | "SUCCEEDED" | "FAILED" | "CANCELLED";

export interface WorkflowNodeConfig {
  prompt?: string;
  title?: string;
  assignees?: string[];
  seconds?: number;
  method?: string;
  url?: string;
  headers?: Record<string, string>;
  body?: unknown;
  timeout?: number;
}

export interface WorkflowNodeSpec {
  key: string;
  name: string;
  type: WorkflowNodeType;
  config: WorkflowNodeConfig;
  x?: number;
  y?: number;
}

export interface WorkflowEdgeSpec {
  from: string;
  to: string;
}

export interface WorkflowGraph {
  nodes: WorkflowNodeSpec[];
  edges: WorkflowEdgeSpec[];
}

export interface WorkflowDefinition {
  id: string;
  code: string;
  name: string;
  description?: string | null;
  status: WorkflowDefinitionStatus;
  graph: WorkflowGraph;
  createdAt?: string;
  updatedAt?: string;
}

export interface WorkflowInstanceNode {
  key: string;
  name: string;
  type: WorkflowNodeType;
  config: WorkflowNodeConfig;
  status: WorkflowNodeStatus;
  output?: Record<string, unknown> | null;
  error?: string | null;
  startedAt?: string | null;
  finishedAt?: string | null;
}

export interface WorkflowInstance {
  id: string;
  code: string;
  name: string;
  triggerSource?: string;
  operatorId?: string;
  status: WorkflowInstanceStatus;
  startedAt?: string | null;
  finishedAt?: string | null;
  graph: WorkflowGraph;
  nodes: WorkflowInstanceNode[];
}

export interface WorkflowRunResult {
  instanceId: string;
  status: WorkflowInstanceStatus;
}