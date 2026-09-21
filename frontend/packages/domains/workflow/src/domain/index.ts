export type WorkflowNodeType =
  | "STATIC_TASK"
  | "BOUNDED_FOREACH"
  | "BOUNDED_RETRY_LOOP"
  | "CONDITIONAL_BRANCH"
  | "AGENT_ISLAND"
  | "DELAY"
  | "HTTP"
  | "MANUAL";
export type WorkflowDefinitionStatus = "DRAFT" | "ENABLED" | "DISABLED";
export type WorkflowInstanceStatus = "RUNNING" | "BLOCKED" | "SUCCEEDED" | "FAILED" | "CANCELLED";
export type WorkflowNodeStatus = "PENDING" | "RUNNING" | "BLOCKED" | "SUCCEEDED" | "FAILED" | "CANCELLED";

export interface WorkflowNodeConfig {
  // STATIC_TASK 通用
  executor?: "shell" | "sql" | "python" | "http" | "container";
  command?: string;
  image?: string;
  env?: Record<string, string>;
  timeoutSeconds?: number;
  retry?: number;

  // BOUNDED_FOREACH
  foreachItems?: unknown;
  foreachTemplateNode?: string;
  foreachMaxParallel?: number;
  foreachHardCap?: number;
  foreachOnItemFailure?: "fail_fast" | "skip" | "collect_errors";

  // BOUNDED_RETRY_LOOP
  retryBody?: string;
  retryCondition?: string;
  retryMaxIterations?: number;
  retryBackoff?: "exponential" | "linear" | "fixed";
  retryBaseDelaySeconds?: number;

  // CONDITIONAL_BRANCH
  branchCondition?: string;

  // AGENT_ISLAND
  islandGoal?: string;
  islandRuntime?: "pi" | "langgraph" | "openhands";
  islandInputSchema?: Record<string, string>;
  islandOutputSchema?: Record<string, string>;
  islandAllowedTools?: string[];
  islandDeniedTools?: string[];
  islandMaxIterations?: number;
  islandTimeoutSeconds?: number;
  islandMaxCostUsd?: number;
  islandMaxSubagentDepth?: number;
  islandIdempotencyKey?: string;
  islandOnConstraintViolation?: "fail" | "best_effort_return";
  islandFallbackNode?: string;
  islandSystemPrompt?: string;

  // DELAY
  delaySeconds?: number;

  // HTTP
  httpMethod?: string;
  httpUrl?: string;
  httpHeaders?: Record<string, string>;
  httpBody?: unknown;
  httpTimeout?: number;

  // MANUAL
  manualTitle?: string;
  manualAssignees?: string[];
}

export interface LoopControl {
  maxIterations?: number;
  maxWallClockSeconds?: number;
  pollIntervalSeconds?: number;
  onExhausted?: string;
}

export interface WorkflowNodeSpec {
  key: string;
  name: string;
  type: WorkflowNodeType;
  config: WorkflowNodeConfig;
  inputMapping?: Record<string, string>;
  outputMapping?: Record<string, string>;
  x?: number;
  y?: number;
}

export interface WorkflowEdgeSpec {
  from: string;
  to: string;
  condition?: string | null;
  type?: "success" | "failure" | "always" | "conditional";
  loopControl?: LoopControl;
}

export interface WorkflowGraph {
  nodes: WorkflowNodeSpec[];
  edges: WorkflowEdgeSpec[];
  nodeTemplates?: Record<string, WorkflowNodeSpec>;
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
  nodeKey: string;
  nodeName: string;
  nodeType: WorkflowNodeType;
  nodeConfig?: WorkflowNodeConfig;
  status: WorkflowNodeStatus;
  output?: Record<string, unknown> | null;
  error?: string | null;
  attempts?: number;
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