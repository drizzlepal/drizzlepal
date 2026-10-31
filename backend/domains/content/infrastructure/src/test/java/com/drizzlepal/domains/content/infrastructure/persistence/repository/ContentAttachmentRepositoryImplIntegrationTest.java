package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKindDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachmentDomainValueObj;
import com.drizzlepal.domains.content.domain.repository.ContentAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.content.infrastructure.AbstractIntegrationTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentAttachmentRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ContentAttachmentRepositoryDomainRepository contentAttachmentRepository;

    @Test
    void saveAndFindByContentId_shouldReturnAttachment() {
        ContentAttachmentDomainValueObj attachment = new ContentAttachmentDomainValueObj("att-1", "content-1",
                "content/content-1/att-1.txt", "demo.txt", "text/plain", 4L, ContentAttachmentKindDomainEnum.OTHER,
                null, null, null, LocalDateTime.now(), Boolean.FALSE, null, null);
        contentAttachmentRepository.save(attachment);

        var found = contentAttachmentRepository.findByContentId("content-1");

        TestIo.input("contentId", "content-1");
        TestIo.output("count", found.size());
        assertEquals(1, found.size());
        assertEquals("demo.txt", found.get(0).getFileName());
        assertTrue(contentAttachmentRepository.findById("att-1").isPresent());
    }

}
