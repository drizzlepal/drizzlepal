package com.drizzlepal.domains.audit.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.OperationLogInfraDataObj;

/**
 * 操作审核日志 Mapper。
 */
public interface OperationLogInfraMapper extends InfrastructureMapper<OperationLogInfraDataObj> { }
