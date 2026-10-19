package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.Map;

import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;

/** 节点执行器函数式接口。 */
@FunctionalInterface
interface NodeExecutor {

    Map<String, Object> run(WorkflowInstance instance, String nodeKey, Map<String, Object> config) throws Exception;
}
