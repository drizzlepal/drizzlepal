package com.drizzlepal.domains.content.infrastructure.persistence.query;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.content.domain.model.aggregate.ContentDomainAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatusDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;
import com.drizzlepal.domains.content.domain.repository.ContentRepositoryDomainRepository;
import com.drizzlepal.domains.content.infrastructure.AbstractIntegrationTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ContentQueryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ContentRepositoryDomainRepository contentRepository;

    @Autowired
    private com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentInfraMapper contentMapper;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        contentMapper.delete(null);
    }

    @Test
    void findPage_shouldFilterByOwnerIdAndType() {
        contentRepository.save(content("content-1", "user-1", "评审记录", ContentTypeDomainEnum.ARTICLE));
        contentRepository.save(content("content-2", "user-1", "技术笔记", ContentTypeDomainEnum.NOTE));
        contentRepository.save(content("content-3", "user-2", "别人的文章", ContentTypeDomainEnum.ARTICLE));

        var page = contentRepository.findPage(1, 10, null, "ARTICLE", null, "user-1");

        TestIo.input("ownerId", "user-1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("评审记录", page.getRecords().get(0).getTitle());
    }

    @Test
    void findPage_shouldFilterByTagIds() {
        contentRepository.save(content("content-1", "user-1", "评审记录", ContentTypeDomainEnum.ARTICLE, List.of("tag-1")));
        contentRepository.save(content("content-2", "user-1", "技术笔记", ContentTypeDomainEnum.NOTE, List.of("tag-2")));

        var page = contentRepository.findPage(1, 10, null, null, List.of("tag-1"), "user-1");

        TestIo.input("tagId", "tag-1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("评审记录", page.getRecords().get(0).getTitle());
    }

    @Test
    void findById_shouldReturnContent() {
        contentRepository.save(content("content-1", "user-1", "评审记录", ContentTypeDomainEnum.ARTICLE));

        ContentDomainAggregate found = contentRepository.findById(new ContentIdDomainValueObj("content-1")).get();

        TestIo.input("contentId", "content-1");
        TestIo.output("title", found.getTitle());
        assertEquals("评审记录", found.getTitle());
    }

    @Test
    void findByIds_shouldReturnMatchedContents() {
        contentRepository.save(content("content-1", "user-1", "评审记录", ContentTypeDomainEnum.ARTICLE));
        contentRepository.save(content("content-2", "user-1", "技术笔记", ContentTypeDomainEnum.NOTE));

        List<ContentDomainAggregate> found = contentRepository
                .findByIds(List.of(new ContentIdDomainValueObj("content-1"), new ContentIdDomainValueObj("content-2")));

        TestIo.output("count", found.size());
        assertEquals(2, found.size());
    }

    private ContentDomainAggregate content(String id, String ownerId, String title, ContentTypeDomainEnum type) {
        return content(id, ownerId, title, type, List.of());
    }

    private ContentDomainAggregate content(String id, String ownerId, String title, ContentTypeDomainEnum type,
            List<String> tagIds) {
        return new ContentDomainAggregate(new ContentIdDomainValueObj(id), ownerId, type, title, "摘要", "MARKDOWN", "正文",
                ContentStatusDomainEnum.PUBLISHED, VisibilityDomainEnum.PUBLIC, null, tagIds);
    }

}
