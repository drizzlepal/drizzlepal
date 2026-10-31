package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentRevisionDomainValueObj;
import com.drizzlepal.domains.content.domain.repository.ContentRevisionRepositoryDomainRepository;
import com.drizzlepal.domains.content.infrastructure.AbstractIntegrationTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ContentRevisionRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ContentRevisionRepositoryDomainRepository contentRevisionRepository;

    @Test
    void appendAndFind_shouldReturnRevision() {
        String contentId = "content-" + UUID.randomUUID();
        contentRevisionRepository.append(new ContentRevisionDomainValueObj("rev-1", contentId, 1, "标题", "摘要", "正文",
                "初始创建", "user-1", LocalDateTime.now()));

        ContentRevisionDomainValueObj found = contentRevisionRepository.findByIdAndRevNo(contentId, 1);

        TestIo.input("contentId", contentId);
        TestIo.output("title", found.getTitle());
        assertEquals("标题", found.getTitle());
        assertEquals(2, contentRevisionRepository.nextRevNo(contentId));
    }
}
