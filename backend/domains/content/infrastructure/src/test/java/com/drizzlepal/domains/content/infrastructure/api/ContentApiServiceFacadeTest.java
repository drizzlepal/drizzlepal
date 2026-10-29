package com.drizzlepal.domains.content.infrastructure.api;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.content.api.command.GetContentByIdRpcApiCommand;
import com.drizzlepal.domains.content.api.result.ContentRpcApiResult;
import com.drizzlepal.domains.content.domain.model.aggregate.Content;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatus;
import com.drizzlepal.domains.content.domain.model.enums.ContentType;
import com.drizzlepal.domains.content.domain.model.enums.Visibility;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.content.domain.port.TagQueryPort;
import com.drizzlepal.domains.content.domain.repository.ContentRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ContentApiServiceFacadeTest {

    @Test
    void getContentById_shouldDelegateAndMapResult() {
        ContentRepository contentRepository = mock(ContentRepository.class);
        TagQueryPort tagQueryPort = mock(TagQueryPort.class);
        Content content = new Content(new ContentId("content-1"), "user-1", ContentType.ARTICLE, "标题", "摘要", "MARKDOWN",
                "正文", ContentStatus.PUBLISHED, Visibility.PUBLIC, null, List.of("tag-1"));
        when(contentRepository.findById(any()).get()).thenReturn(content);
        when(tagQueryPort.findByIds(List.of("tag-1")))
                .thenReturn(List.of(new TagInfo("tag-1", "工作", List.of("cat-1"), "#ff0000", null)));
        ContentApiServiceFacade facade = new ContentApiServiceFacade(contentRepository, tagQueryPort);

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
