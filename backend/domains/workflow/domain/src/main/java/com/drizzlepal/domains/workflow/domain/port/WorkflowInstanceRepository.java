package com.drizzlepal.domains.workflow.domain.port;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;

import java.util.List;
import java.util.Optional;

/**
 * 工作流实例仓储端口。
 */
public interface WorkflowInstanceRepository {

    /**
     * 保存实例（新增或更新，带乐观锁版本号）。
     */
    WorkflowInstance save(WorkflowInstance instance);

    /**
     * 根据 ID 查找实例。
     */
    Optional<WorkflowInstance> findById(String id);

    /**
     * 分页查询实例。
     */
    PageResult<WorkflowInstance> page(Pageable pageable, String code, String operatorId, WorkflowInstanceStatus status);

    /**
     * 查找指定定义的活跃实例（非终态）。
     */
    List<WorkflowInstance> findActiveByDefinitionId(String workflowDefinitionId);
}