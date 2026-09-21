import type {
  WorkflowDefinition,
  WorkflowGraph,
  WorkflowInstance,
  WorkflowInstanceStatus,
  WorkflowRunResult,
} from "../domain";
import type { PageResult } from "@workspace/domains-common/domain";

export interface WorkflowDefinitionPageQuery {
  page?: number;
  size?: number;
  keyword?: string;
  status?: string;
}

export interface WorkflowInstancePageQuery {
  page?: number;
  size?: number;
  code?: string;
  status?: WorkflowInstanceStatus | "";
}

export interface CreateWorkflowDefinitionPayload {
  code: string;
  name: string;
  description?: string | null;
  graph: WorkflowGraph;
}

export type UpdateWorkflowDefinitionPayload = CreateWorkflowDefinitionPayload;

export interface ApproveWorkflowNodePayload {
  approve: boolean;
  comment?: string;
}

export interface WorkflowApi {
  fetchDefinitions(query?: WorkflowDefinitionPageQuery): Promise<PageResult<WorkflowDefinition>>;
  createDefinition(payload: CreateWorkflowDefinitionPayload): Promise<WorkflowDefinition>;
  updateDefinition(id: string, payload: UpdateWorkflowDefinitionPayload): Promise<WorkflowDefinition>;
  deleteDefinition(id: string): Promise<void>;
  publishDefinition(id: string): Promise<WorkflowDefinition>;
  disableDefinition(id: string): Promise<WorkflowDefinition>;
  runDefinition(id: string): Promise<WorkflowRunResult>;
  fetchInstances(query?: WorkflowInstancePageQuery): Promise<PageResult<WorkflowInstance>>;
  fetchInstance(id: string): Promise<WorkflowInstance>;
  cancelInstance(id: string): Promise<WorkflowInstance>;
  approveNode(instanceId: string, nodeKey: string, payload: ApproveWorkflowNodePayload): Promise<WorkflowInstance>;
}