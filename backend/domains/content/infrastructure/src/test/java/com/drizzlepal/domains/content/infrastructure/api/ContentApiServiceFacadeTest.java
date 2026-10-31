package com.drizzlepal.domains.content.infrastructure.api;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.content.api.command.GetContentByIdRpcApiCommand;
import com.drizzlepal.domains.content.api.result.ContentRpcApiResult;
import com.drizzlepal.domains.content.domain.model.aggregate.ContentDomainAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatusDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.content.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.content.domain.repository.ContentRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ContentApiServiceFacadeTest {

    @Test
    void getContentById_shouldDelegateAndMapResult() {
        ContentRepositoryDomainRepository contentRepository = mock(ContentRepositoryDomainRepository.class);
        TagQueryPortDomainPort tagQueryPort = mock(TagQueryPortDomainPort.class);
        ContentDomainAggregate content = new ContentDomainAggregate(new ContentIdDomainValueObj("content-1"), "user-1",
                ContentTypeDomainEnum.ARTICLE, "标题", "摘要", "MARKDOWN", "正文", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC, null, List.of("tag-1"));
        when(contentRepository.findById(any())).thenReturn(Optional.of(content));
        when(tagQueryPort.findByIds(List.of("tag-1")))
                .thenReturn(List.of(new TagInfoDomainValueObj("tag-1", "工作", List.of("cat-1"), "#ff0000", null)));
        ContentApiServiceFacadeInfraApi facade = new ContentApiServiceFacadeInfraApi(contentRepository, tagQueryPort);

        ContentRpcApiResult result = facade.getContentById(new GetContentByIdRpcApiCommand("content-1"));

        TestIo.input("contentId", "content-1");
        TestIo.output("title", result.getTitle());
        TestIo.output("tagCount", result.getTags().size());
        assertEquals("content-1", result.getId());
        assertEquals("标题", result.getTitle());
        assertEquals(1, result.getTags().size());
        assertEquals("工作", result.getTags().get(0).getName());
    }

}
