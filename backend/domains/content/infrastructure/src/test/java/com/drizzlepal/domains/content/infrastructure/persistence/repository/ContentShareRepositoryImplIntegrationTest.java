package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentShareDomainValueObj;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepositoryDomainRepository;
import com.drizzlepal.domains.content.infrastructure.AbstractIntegrationTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentShareRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ContentShareRepositoryDomainRepository contentShareRepository;

    @Test
    void saveAndFindByToken_shouldReturnShare() {
        ContentShareDomainValueObj share = new ContentShareDomainValueObj("token-1", "content-1",
                LocalDateTime.now().plusDays(7), LocalDateTime.now());
        contentShareRepository.save(share);

        var found = contentShareRepository.findByToken("token-1");

        TestIo.input("token", "token-1");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("content-1", found.get().getContentId());
    }

}
