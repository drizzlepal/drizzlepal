"use server";

import { createWorkflowApi } from "@workspace/domains-workflow/infrastructure";
import { serverFetch } from "./server/fetch";

const api = createWorkflowApi(serverFetch);

export const fetchWorkflowDefinitions = api.fetchDefinitions;
export const createWorkflowDefinition = api.createDefinition;
export const updateWorkflowDefinition = api.updateDefinition;
export const deleteWorkflowDefinition = api.deleteDefinition;
export const publishWorkflowDefinition = api.publishDefinition;
export const disableWorkflowDefinition = api.disableDefinition;
export const runWorkflowDefinition = api.runDefinition;
export const fetchWorkflowInstances = api.fetchInstances;
export const fetchWorkflowInstance = api.fetchInstance;
export const cancelWorkflowInstance = api.cancelInstance;
export const resumeWorkflowInstance = api.resumeInstance;
export const approveWorkflowNode = api.approveNode;

export type {
  CreateWorkflowDefinitionPayload,
  UpdateWorkflowDefinitionPayload,
  WorkflowDefinitionPageQuery,
  ApproveWorkflowNodePayload,
  WorkflowInstancePageQuery,
} from "@workspace/domains-workflow/application";
export type {
  WorkflowDefinition,
  WorkflowGraph,
  WorkflowNodeConfig,
  WorkflowNodeSpec,
  WorkflowNodeType,
  WorkflowEdgeSpec,
  WorkflowDefinitionStatus,
  WorkflowInstance,
  WorkflowInstanceNode,
  WorkflowInstanceStatus,
  WorkflowNodeStatus,
  WorkflowRunResult,
} from "@workspace/domains-workflow/domain";