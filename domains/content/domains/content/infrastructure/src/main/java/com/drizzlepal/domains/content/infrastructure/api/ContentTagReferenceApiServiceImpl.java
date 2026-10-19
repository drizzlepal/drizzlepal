package com.drizzlepal.domains.content.infrastructure.api;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.api.service.AbstractApiService;
import com.drizzlepal.domains.content.api.service.ContentTagReferenceApiService;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentTagMapper;

/**
 * content 域标签引用门面实现：统计/重映射 content_tag 中的标签引用。
 */
@Component
@DubboService
public class ContentTagReferenceApiServiceImpl extends AbstractApiService
        implements ContentTagReferenceApiService {

    private final ContentTagMapper contentTagMapper;

    public ContentTagReferenceApiServiceImpl(ContentTagMapper contentTagMapper) {
        this.contentTagMapper = contentTagMapper;
    }

    @Override
    public long countTagReferences(String tagId) {
        return contentTagMapper.countByTagId(tagId);
    }

    @Override
    public long remapTagReferences(String fromTagId, String toTagId) {
        return contentTagMapper.remapTagId(fromTagId, toTagId);
    }

}
