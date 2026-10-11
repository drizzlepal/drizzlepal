package com.drizzlepal.domains.content.infrastructure.api;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;

import com.drizzlepal.domains.content.api.command.ApiGetContentByIdCommand;
import com.drizzlepal.domains.content.api.result.ApiContentResult;
import com.drizzlepal.domains.content.api.result.ApiContentTagResult;
import com.drizzlepal.domains.content.api.service.ContentApiService;
import com.drizzlepal.domains.content.application.query.ContentQuery;
import com.drizzlepal.domains.content.domain.model.aggregate.Content;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.content.domain.port.TagQueryPort;
import com.drizzlepal.domains.common.api.service.AbstractApiService;

@DubboService
public class ContentApiServiceFacade extends AbstractApiService implements ContentApiService {

    private final ContentQuery contentQuery;

    private final TagQueryPort tagQueryPort;

    public ContentApiServiceFacade(ContentQuery contentQuery, TagQueryPort tagQueryPort) {
        this.contentQuery = contentQuery;
        this.tagQueryPort = tagQueryPort;
    }

    @Override
    public ApiContentResult getContentById(ApiGetContentByIdCommand command) {
        Content content = contentQuery.findById(new ContentId(command.getId()));
        List<ApiContentTagResult> tags = tagQueryPort.findByIds(content.getTagIds()).stream().map(this::toApiTagResult)
                .toList();
        return new ApiContentResult(content.getId().getValue(), content.getOwnerId(), content.getType().name(),
                content.getTitle(), content.getSummary(), content.getBodyFormat(), content.getBody(),
                content.getStatus().name(), content.getVisibility().name(), tags);
    }

    private ApiContentTagResult toApiTagResult(TagInfo tagInfo) {
        return new ApiContentTagResult(
                tagInfo.getId(), tagInfo.getName(), tagInfo.getCategoryIds(), tagInfo.getColor());
    }

}
