/**
 * 工作流类型定义
 * 与后端 domain 层保持一致
 */

// ==================== 节点类型 ====================

export type WorkflowNodeType =
  | 'STATIC_TASK'
  | 'BOUNDED_FOREACH'
  | 'BOUNDED_RETRY_LOOP'
  | 'CONDITIONAL_BRANCH'
  | 'AGENT_ISLAND'
  | 'DELAY'
  | 'HTTP'
  | 'MANUAL';

export interface WorkflowNodeConfig {
  // STATIC_TASK 通用
  executor?: 'shell' | 'sql' | 'python' | 'http' | 'container';
  command?: string;
  image?: string;
  env?: Record<string, string>;
  timeoutSeconds?: number;
  retry?: number;

  // BOUNDED_FOREACH
  foreachItems?: unknown; // 表达式或列表
  foreachTemplateNode?: string; // 引用 node_templates 中的模板
  foreachMaxParallel?: number;
  foreachHardCap?: number;
  foreachOnItemFailure?: 'fail_fast' | 'skip' | 'collect_errors';

  // BOUNDED_RETRY_LOOP
  retryBody?: string; // 引用 node_templates 中的模板
  retryCondition?: string;
  retryMaxIterations?: number;
  retryBackoff?: 'exponential' | 'linear' | 'fixed';
  retryBaseDelaySeconds?: number;

  // CONDITIONAL_BRANCH
  branchCondition?: string;

  // AGENT_ISLAND
  islandGoal?: string;
  islandRuntime?: 'pi' | 'langgraph' | 'openhands';
  islandInputSchema?: Record<string, string>;
  islandOutputSchema?: Record<string, string>;
  islandAllowedTools?: string[];
  islandDeniedTools?: string[];
  islandMaxIterations?: number;
  islandTimeoutSeconds?: number;
  islandMaxCostUsd?: number;
  islandMaxSubagentDepth?: number;
  islandIdempotencyKey?: string;
  islandOnConstraintViolation?: 'fail' | 'best_effort_return';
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
  type?: 'success' | 'failure' | 'always' | 'conditional';
  loopControl?: LoopControl;
}

export interface WorkflowGraph {
  nodes: WorkflowNodeSpec[];
  edges: WorkflowEdgeSpec[];
  nodeTemplates?: Record<string, WorkflowNodeSpec>; // 可复用的节点模板
}

// ==================== 流程定义 ====================

export type WorkflowDefinitionStatus = 'DRAFT' | 'ENABLED' | 'DISABLED';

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

// ==================== 风险分析 ====================

export type LoopVerdict = 'provably_terminating' | 'engineering_bounded_deterministic' | 'engineering_bounded_nondeterministic';

export interface DetectedLoop {
  header: string;
  nodes: string[];
  exitEdges: string[];
  loopControl: LoopControl;
  nestedIslands: string[];
}

export interface WorkflowValidationResult {
  valid: boolean;
  errors: string[];
  detectedLoops: DetectedLoop[];
  standaloneIslands: string[];
  verdict: LoopVerdict;
  worstCaseWallClockSeconds: number;
}

// ==================== 流程实例 ====================

export type WorkflowInstanceStatus = 'RUNNING' | 'BLOCKED' | 'SUCCEEDED' | 'FAILED' | 'CANCELLED';

export type WorkflowNodeStatus = 'PENDING' | 'RUNNING' | 'BLOCKED' | 'SUCCEEDED' | 'FAILED' | 'CANCELLED';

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

export interface WorkflowEvent {
  type: string;
  nodeKey?: string;
  timestamp: string;
  detail?: Record<string, unknown>;
}

export interface WorkflowInstance {
  id: string;
  code: string;
  name: string;
  status: WorkflowInstanceStatus;
  triggerSource?: string | null;
  input?: Record<string, unknown>;
  variables?: Record<string, unknown>;
  events?: WorkflowEvent[];
  nodes: WorkflowInstanceNode[];
  operatorId?: string | null;
  startedAt?: string | null;
  finishedAt?: string | null;
}

export interface WorkflowContext {
  // 全局上下文
  global: {
    instanceId: string;
    code: string;
    name: string;
    status: WorkflowInstanceStatus;
    input: Record<string, unknown>;
    variables: Record<string, unknown>;
    startedAt?: string | null;
    finishedAt?: string | null;
    operatorId?: string | null;
  };
  // 节点上下文
  node?: NodeContext;
}

export interface NodeContext {
  nodeKey: string;
  nodeName: string;
  nodeType: WorkflowNodeType;
  status: WorkflowNodeStatus;
  output: Record<string, unknown>;
  error?: string | null;
  attempts?: number;
  startedAt?: string | null;
  finishedAt?: string | null;
  // AI Agent 特有上下文
  agent?: AgentContext;
}

export interface AgentContext {
  messages?: AgentMessage[];
  tools?: AgentTool[];
  systemPrompt?: string;
  tokenUsage?: {
    promptTokens?: number;
    completionTokens?: number;
    totalTokens?: number;
  };
  cost?: number;
  model?: string;
  duration?: number;
}

export interface AgentMessage {
  role: 'system' | 'user' | 'assistant' | 'tool';
  content: string;
  timestamp?: string;
  tokenCount?: number;
}

export interface AgentTool {
  name: string;
  description?: string;
  input?: unknown;
  output?: unknown;
}

// ==================== 命令 ====================

export interface CreateWorkflowDefinitionCommand {
  code: string;
  name: string;
  description?: string;
  graph: WorkflowGraph;
}

export interface UpdateWorkflowDefinitionCommand {
  code?: string;
  name?: string;
  description?: string;
  graph?: WorkflowGraph;
}

export interface RunWorkflowResult {
  instanceId: string;
  status: WorkflowInstanceStatus;
}

// ==================== 分页 ====================

export interface PageResult<T> {
  records: T[];
  total: number;
}

export interface Pageable {
  page: number;
  size: number;
}