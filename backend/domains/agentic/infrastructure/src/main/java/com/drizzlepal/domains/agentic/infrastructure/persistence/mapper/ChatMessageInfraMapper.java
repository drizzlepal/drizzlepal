package com.drizzlepal.domains.agentic.infrastructure.persistence.mapper;

import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ChatMessageInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import org.apache.ibatis.annotations.Mapper;

/** 消息持久化映射器。 */
@Mapper
public  interface ChatMessageInfraMapper extends InfrastructureMapper<ChatMessageInfraDataObj> {
}