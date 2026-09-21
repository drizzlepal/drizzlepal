package com.drizzlepal.domains.content.infrastructure.persistence.query;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.content.application.query.ContentQuery;
import com.drizzlepal.domains.content.domain.model.aggregate.Content;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatus;
import com.drizzlepal.domains.content.domain.model.enums.ContentType;
import com.drizzlepal.domains.content.domain.model.enums.Visibility;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;
import com.drizzlepal.domains.content.domain.repository.ContentRepository;
import com.drizzlepal.domains.content.infrastructure.AbstractIntegrationTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ContentQueryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ContentQuery contentQuery;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentMapper contentMapper;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        contentMapper.delete(null);
    }

    @Test
    void findPage_shouldFilterByOwnerIdAndType() {
        contentRepository.save(content("content-1", "user-1", "评审记录", ContentType.ARTICLE));
        contentRepository.save(content("content-2", "user-1", "技术笔记", ContentType.NOTE));
        contentRepository.save(content("content-3", "user-2", "别人的文章", ContentType.ARTICLE));

        var page = contentQuery.findPage(1, 10, null, "ARTICLE", null, "user-1");

        TestIo.input("ownerId", "user-1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("评审记录", page.getRecords().get(0).getTitle());
    }

    @Test
    void findPage_shouldFilterByTagIds() {
        contentRepository.save(content("content-1", "user-1", "评审记录", ContentType.ARTICLE, List.of("tag-1")));
        contentRepository.save(content("content-2", "user-1", "技术笔记", ContentType.NOTE, List.of("tag-2")));

        var page = contentQuery.findPage(1, 10, null, null, List.of("tag-1"), "user-1");

        TestIo.input("tagId", "tag-1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("评审记录", page.getRecords().get(0).getTitle());
    }

    @Test
    void findById_shouldReturnContent() {
        contentRepository.save(content("content-1", "user-1", "评审记录", ContentType.ARTICLE));

        Content found = contentQuery.findById(new ContentId("content-1"));

        TestIo.input("contentId", "content-1");
        TestIo.output("title", found.getTitle());
        assertEquals("评审记录", found.getTitle());
    }

    @Test
    void findByIds_shouldReturnMatchedContents() {
        contentRepository.save(content("content-1", "user-1", "评审记录", ContentType.ARTICLE));
        contentRepository.save(content("content-2", "user-1", "技术笔记", ContentType.NOTE));

        List<Content> found = contentQuery.findByIds(List.of(new ContentId("content-1"), new ContentId("content-2")));

        TestIo.output("count", found.size());
        assertEquals(2, found.size());
    }

    private Content content(String id, String ownerId, String title, ContentType type) {
        return content(id, ownerId, title, type, List.of());
    }

    private Content content(String id, String ownerId, String title, ContentType type, List<String> tagIds) {
        return new Content(new ContentId(id), ownerId, type, title, "摘要", "MARKDOWN", "正文", ContentStatus.PUBLISHED,
                Visibility.PUBLIC, null, tagIds);
    }

}
