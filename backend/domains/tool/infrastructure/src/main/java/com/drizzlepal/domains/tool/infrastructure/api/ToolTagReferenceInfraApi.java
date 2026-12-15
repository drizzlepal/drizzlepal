package com.drizzlepal.domains.tool.infrastructure.api;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.api.ToolTagReferenceRpcApi;
import com.drizzlepal.domains.tool.infrastructure.persistence.mapper.ToolTagInfraMapper;

/**
 * tool 域标签引用门面实现：统计/重映射 tool_tag 中的标签引用。
 */
@Component
public class ToolTagReferenceInfraApi implements ToolTagReferenceRpcApi, InfrastructureApi {

    /** 工具标签持久化映射器，用于标签引用统计与重映射。 */
    private final ToolTagInfraMapper toolTagMapper;

    /** 构造tool 域标签引用门面实现：统计/重映射 tool_tag 中的标签引用。 */
    public ToolTagReferenceInfraApi(ToolTagInfraMapper toolTagMapper) {
        this.toolTagMapper = toolTagMapper;
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tag-metadata.read")
    public long countTagReferences(String tagId) {
        return toolTagMapper.countByTagId(tagId);
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tags.update")
    public long remapTagReferences(String fromTagId, String toTagId) {
        return toolTagMapper.remapTagId(fromTagId, toTagId);
    }

}
