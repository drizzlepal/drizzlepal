package com.drizzlepal.domains.workflow.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drizzlepal.domains.workflow.infrastructure.persistence.dataobject.WorkflowInstanceDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作流实例 MyBatis-Plus Mapper。
 */
@Mapper
public interface WorkflowInstanceMapper extends BaseMapper<WorkflowInstanceDO> {

    /**
     * 分页查询（自定义 SQL 以支持乐观锁版本号）。
     */
    List<WorkflowInstanceDO> selectPage(@Param("page") int page, @Param("size") int size, @Param("offset") int offset,
            @Param("code") String code, @Param("operatorId") String operatorId, @Param("status") String status);

    /**
     * 查询总数。
     */
    Long selectPageCount(@Param("code") String code, @Param("operatorId") String operatorId,
            @Param("status") String status);

    /**
     * 查找指定定义的活跃实例（非终态）。
     */
    List<WorkflowInstanceDO> selectActiveByDefinitionId(@Param("workflowDefinitionId") String workflowDefinitionId);
}