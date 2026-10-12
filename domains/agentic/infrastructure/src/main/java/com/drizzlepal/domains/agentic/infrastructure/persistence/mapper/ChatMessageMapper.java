package com.drizzlepal.domains.agentic.infrastructure.persistence.mapper;

import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ChatMessageDO;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import org.apache.ibatis.annotations.Mapper;

/** 消息持久化映射器。 */
@Mapper
public interface ChatMessageMapper extends InfrastructureMapper<ChatMessageDO> {
}