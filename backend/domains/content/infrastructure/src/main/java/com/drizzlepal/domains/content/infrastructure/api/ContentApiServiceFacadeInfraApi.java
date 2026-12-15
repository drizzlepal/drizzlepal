package com.drizzlepal.domains.content.infrastructure.api;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;

import com.drizzlepal.domains.content.api.ContentRpcApi;
import com.drizzlepal.domains.content.api.command.GetContentByIdRpcApiCommand;
import com.drizzlepal.domains.content.api.result.ContentRpcApiResult;
import com.drizzlepal.domains.content.api.result.ContentTagRpcApiResult;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.content.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.content.domain.repository.ContentRepositoryDomainRepository;

@DubboService
public class ContentApiServiceFacadeInfraApi implements ContentRpcApi, InfrastructureApi {

    /** 内容领域仓储。 */
    private final ContentRepositoryDomainRepository contentRepository;

    /** 标签查询端口。 */
    private final TagQueryPortDomainPort tagQueryPort;

    /** 构造ContentApiServiceFacadeInfraApi。 */
    public ContentApiServiceFacadeInfraApi(ContentRepositoryDomainRepository contentRepository,
            TagQueryPortDomainPort tagQueryPort) {
        this.contentRepository = contentRepository;
        this.tagQueryPort = tagQueryPort;
    }

    @Override
    @TraceLog
    @RequirePermission("api.content.public.read")
    public ContentRpcApiResult getContentById(GetContentByIdRpcApiCommand command) {
        return contentRepository.findById(new ContentIdDomainValueObj(command.getId())).map(content -> {
            List<ContentTagRpcApiResult> tags = tagQueryPort.findByIds(content.getTagIds()).stream()
                    .map(this::toApiTagResult).toList();
            return new ContentRpcApiResult(content.getId().getValue(), content.getOwnerId(), content.getType().name(),
                    content.getTitle(), content.getSummary(), content.getBodyFormat(), content.getBody(),
                    content.getStatus().name(), content.getVisibility().name(), tags);
        }).get();
    }

    private ContentTagRpcApiResult toApiTagResult(TagInfoDomainValueObj tagInfo) {
        return new ContentTagRpcApiResult(tagInfo.getId(), tagInfo.getName(), tagInfo.getCategoryIds(),
                tagInfo.getColor());
    }

}
