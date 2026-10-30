package com.drizzlepal.domains.agentic.infrastructure.persistence.mapper;

import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ProviderInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import org.apache.ibatis.annotations.Mapper;

/** 提供商持久化映射器。 */
@Mapper
public  interface ProviderInfraMapper extends InfrastructureMapper<ProviderInfraDataObj> {
}