package com.drizzlepal.domains.content.infrastructure.api;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;

import com.drizzlepal.domains.content.api.ContentRpcApi;
import com.drizzlepal.domains.content.api.command.GetContentByIdRpcApiCommand;
import com.drizzlepal.domains.content.api.result.ContentRpcApiResult;
import com.drizzlepal.domains.content.api.result.ContentTagRpcApiResult;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.content.domain.port.TagQueryPort;
import com.drizzlepal.domains.content.domain.repository.ContentRepository;

@DubboService
public class ContentApiServiceFacade implements ContentRpcApi {

    private final ContentRepository contentRepository;

    private final TagQueryPort tagQueryPort;

    public ContentApiServiceFacade(ContentRepository contentRepository, TagQueryPort tagQueryPort) {
        this.contentRepository = contentRepository;
        this.tagQueryPort = tagQueryPort;
    }

    @Override
    public ContentRpcApiResult getContentById(GetContentByIdRpcApiCommand command) {
        return contentRepository.findById(new ContentId(command.getId())).map(content -> {
            List<ContentTagRpcApiResult> tags = tagQueryPort.findByIds(content.getTagIds()).stream()
                    .map(this::toApiTagResult).toList();
            return new ContentRpcApiResult(content.getId().getValue(), content.getOwnerId(), content.getType().name(),
                    content.getTitle(), content.getSummary(), content.getBodyFormat(), content.getBody(),
                    content.getStatus().name(), content.getVisibility().name(), tags);
        }).get();
    }

    private ContentTagRpcApiResult toApiTagResult(TagInfo tagInfo) {
        return new ContentTagRpcApiResult(tagInfo.getId(), tagInfo.getName(), tagInfo.getCategoryIds(),
                tagInfo.getColor());
    }

}
