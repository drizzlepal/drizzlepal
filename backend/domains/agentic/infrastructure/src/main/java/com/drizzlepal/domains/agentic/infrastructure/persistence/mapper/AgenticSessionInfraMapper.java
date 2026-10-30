package com.drizzlepal.domains.agentic.infrastructure.persistence.mapper;

import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.SessionInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import org.apache.ibatis.annotations.Mapper;

/** 会话持久化映射器。 */
@Mapper
public  interface AgenticSessionInfraMapper extends InfrastructureMapper<SessionInfraDataObj> {
}