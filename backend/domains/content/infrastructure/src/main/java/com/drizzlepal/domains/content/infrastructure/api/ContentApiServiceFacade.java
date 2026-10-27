package com.drizzlepal.domains.content.infrastructure.api;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;

import com.drizzlepal.domains.content.api.command.ApiGetContentByIdCommand;
import com.drizzlepal.domains.content.api.result.ApiContentResult;
import com.drizzlepal.domains.content.api.result.ApiContentTagResult;
import com.drizzlepal.domains.content.api.service.ContentApiService;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.content.domain.port.TagQueryPort;
import com.drizzlepal.domains.content.domain.repository.ContentRepository;

@DubboService
public class ContentApiServiceFacade implements ContentApiService {

    private final ContentRepository contentRepository;

    private final TagQueryPort tagQueryPort;

    public ContentApiServiceFacade(ContentRepository contentRepository, TagQueryPort tagQueryPort) {
        this.contentRepository = contentRepository;
        this.tagQueryPort = tagQueryPort;
    }

    @Override
    public ApiContentResult getContentById(ApiGetContentByIdCommand command) {
        return contentRepository.findById(new ContentId(command.getId())).map(content -> {
            List<ApiContentTagResult> tags = tagQueryPort.findByIds(content.getTagIds()).stream()
                    .map(this::toApiTagResult).toList();
            return new ApiContentResult(content.getId().getValue(), content.getOwnerId(), content.getType().name(),
                    content.getTitle(), content.getSummary(), content.getBodyFormat(), content.getBody(),
                    content.getStatus().name(), content.getVisibility().name(), tags);
        }).get();
    }

    private ApiContentTagResult toApiTagResult(TagInfo tagInfo) {
        return new ApiContentTagResult(tagInfo.getId(), tagInfo.getName(), tagInfo.getCategoryIds(),
                tagInfo.getColor());
    }

}
