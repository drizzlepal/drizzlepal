package com.drizzlepal.domains.audit.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.OperationLogInfraDataObj;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.mapping.StatementType;

/**
 * 操作审核日志 Mapper。
 */
public interface OperationLogInfraMapper extends InfrastructureMapper<OperationLogInfraDataObj> {

    /**
     * 创建未来分区（调用 audit.create_future_partitions 函数）。
     *
     * @param monthsAhead 向前创建的月数
     */
    @Insert("SELECT audit.create_future_partitions(#{monthsAhead})")
    @Options(statementType = StatementType.CALLABLE)
    void createFuturePartitions(int monthsAhead);

    /**
     * 分离过期分区（调用 audit.detach_old_partitions 函数）。
     *
     * @param retentionMonths 保留月数
     */
    @Insert("SELECT audit.detach_old_partitions(#{retentionMonths})")
    @Options(statementType = StatementType.CALLABLE)
    void detachOldPartitions(int retentionMonths);
}