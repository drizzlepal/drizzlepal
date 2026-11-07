package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;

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
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentInfraDataObj;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentInfraMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ContentRepositoryDomainRepository contentRepository;

    @Autowired
    private ContentInfraMapper contentMapper;

    @Test
    void saveAndFindById_shouldReturnSavedContent() {
        ContentDomainAggregate saved = contentRepository.save(content("content-1", "user-1", "内容标题", List.of("tag-1")));

        Optional<ContentDomainAggregate> found = contentRepository.findById(new ContentIdDomainValueObj("content-1"));

        TestIo.input("contentId", "content-1");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("内容标题", found.get().getTitle());
        assertEquals(List.of("tag-1"), found.get().getTagIds());
        assertEquals("operator-1", saved.getCreatedBy());
        assertEquals("operator-1", saved.getUpdatedBy());
    }

    @Test
    void save_shouldPersistOperatorAuditFields() {
        contentRepository.save(content("content-audit", "user-1", "审计内容", List.of()));

        ContentInfraDataObj dataObject = contentMapper.selectById("content-audit");

        TestIo.input("operatorId", "operator-1");
        TestIo.output("createdBy", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getUpdatedBy());
    }

    @Test
    void deleteById_shouldSoftDeleteContent() {
        contentRepository.save(content("content-delete", "user-1", "待删除内容", List.of()));

        contentRepository.deleteById(new ContentIdDomainValueObj("content-delete"));

        ContentInfraDataObj dataObject = contentMapper.selectById("content-delete");

        TestIo.input("contentId", "content-delete");
        TestIo.output("deleted", dataObject.getDeleted());
        assertTrue(dataObject.getDeleted());
        assertFalse(contentRepository.findById(new ContentIdDomainValueObj("content-delete")).isPresent());
    }

    @Test
    void increaseHeatScore_shouldIncrementAtomically() {
        contentRepository.save(content("content-heat", "user-1", "热度内容", List.of()));

        TestIo.input("contentId", "content-heat");
        contentRepository.increaseHeatScore(new ContentIdDomainValueObj("content-heat"));
        contentRepository.increaseHeatScore(new ContentIdDomainValueObj("content-heat"));

        Optional<ContentDomainAggregate> found = contentRepository
                .findById(new ContentIdDomainValueObj("content-heat"));
        assertTrue(found.isPresent());
        TestIo.output("heatScore", found.get().getHeatScore());
        assertEquals(2, found.get().getHeatScore());
    }

    private ContentDomainAggregate content(String id, String ownerId, String title, List<String> tagIds) {
        return new ContentDomainAggregate(new ContentIdDomainValueObj(id), ownerId, ContentTypeDomainEnum.ARTICLE,
                title, "摘要", "MARKDOWN", "正文", ContentStatusDomainEnum.PUBLISHED, VisibilityDomainEnum.PUBLIC, null,
                tagIds);
    }

}
