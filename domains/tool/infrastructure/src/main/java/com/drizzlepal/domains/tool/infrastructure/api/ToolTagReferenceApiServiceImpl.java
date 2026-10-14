package com.drizzlepal.domains.tool.infrastructure.api;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.api.service.AbstractApiService;
import com.drizzlepal.domains.tool.api.service.ToolTagReferenceApiService;
import com.drizzlepal.domains.tool.infrastructure.persistence.mapper.ToolTagMapper;

/**
 * tool 域标签引用门面实现：统计/重映射 tool_tag 中的标签引用。
 */
@Component
public class ToolTagReferenceApiServiceImpl extends AbstractApiService
        implements ToolTagReferenceApiService {

    private final ToolTagMapper toolTagMapper;

    public ToolTagReferenceApiServiceImpl(ToolTagMapper toolTagMapper) {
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
