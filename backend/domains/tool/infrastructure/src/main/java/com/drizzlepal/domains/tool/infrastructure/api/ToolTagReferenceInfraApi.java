package com.drizzlepal.domains.tool.infrastructure.api;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.api.ToolTagReferenceRpcApi;
import com.drizzlepal.domains.tool.infrastructure.persistence.mapper.ToolTagInfraMapper;

/**
 * tool 域标签引用门面实现：统计/重映射 tool_tag 中的标签引用。
 */
@Component
public  class ToolTagReferenceInfraApi implements ToolTagReferenceRpcApi, InfrastructureApi {

    private final ToolTagInfraMapper toolTagMapper;

    public ToolTagReferenceInfraApi (ToolTagInfraMapper toolTagMapper) {
        this.toolTagMapper = toolTagMapper;
    }

    @Override
    public long countTagReferences(String tagId) {
        return toolTagMapper.countByTagId(tagId);
    }

    @Override
    public long remapTagReferences(String fromTagId, String toTagId) {
        return toolTagMapper.remapTagId(fromTagId, toTagId);
    }

}
