"use server";

import { createTaskCenterApi } from "@workspace/domains-taskcenter/infrastructure";
import { serverFetch } from "./server/fetch";

const api = createTaskCenterApi(serverFetch);

export const fetchTaskDefinitions = api.fetchTaskDefinitions;
export const createTaskDefinition = api.createTaskDefinition;
export const updateTaskDefinition = api.updateTaskDefinition;
export const deleteTaskDefinition = api.deleteTaskDefinition;
export const fetchTaskExecutions = api.fetchTaskExecutions;
export const triggerTask = api.triggerTask;
export const cancelTask = api.cancelTask;
export const fetchTaskLogs = api.fetchTaskLogs;

export type {
  CreateTaskDefinitionPayload,
  TaskDefinitionPageQuery,
  TaskExecutionPageQuery,
  TriggerTaskPayload,
  UpdateTaskDefinitionPayload,
} from "@workspace/domains-taskcenter/application";
export type { TaskDefinition, TaskExecution, TaskLog } from "@workspace/domains-taskcenter/domain";
