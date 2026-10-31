package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;
import com.drizzlepal.domains.tag.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryInfraDataObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryInfraMapper;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TagCategoryRepositoryDomainRepository tagCategoryRepository;

    @Autowired
    private TagCategoryInfraMapper tagCategoryMapper;

    @Test
    void saveAndFindById_shouldReturnSavedCategory() {
        TagCategoryDomainAggregate category = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj("cat-root"), "Backend", null, 1, "desc");
        tagCategoryRepository.save(category);

        Optional<TagCategoryDomainAggregate> found = tagCategoryRepository
                .findById(new TagCategoryIdDomainValueObj("cat-root"));

        TestIo.input("categoryId", "cat-root");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("Backend", found.get().getName());
    }

    @Test
    void save_shouldPersistOperatorAuditFields() {
        TagCategoryDomainAggregate category = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj("cat-audit"), "Audit", null, 3, null);
        tagCategoryRepository.save(category);

        TagCategoryInfraDataObj dataObject = tagCategoryMapper.selectById("cat-audit");

        TestIo.input("operatorId", "operator-1");
        TestIo.output("createdBy", dataObject.getCreatedBy());
        assertNotNull(dataObject.getCreatedAt());
        assertEquals("operator-1", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getUpdatedBy());
        assertNotNull(dataObject.getUpdatedAt());
    }

    @Test
    void deleteById_shouldHideCategoryFromReadsAndPersistDeletedBy() {
        TagCategoryDomainAggregate category = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj("cat-delete"), "ToDelete", null, 2, null);
        tagCategoryRepository.save(category);
        tagCategoryRepository.deleteById(new TagCategoryIdDomainValueObj("cat-delete"));

        Optional<TagCategoryDomainAggregate> found = tagCategoryRepository
                .findById(new TagCategoryIdDomainValueObj("cat-delete"));
        TagCategoryInfraDataObj dataObject = tagCategoryMapper.selectById("cat-delete");

        TestIo.input("categoryId", "cat-delete");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isEmpty());
        assertEquals(Boolean.TRUE, dataObject.getDeleted());
        assertEquals("operator-1", dataObject.getDeletedBy());
        assertNotNull(dataObject.getDeletedAt());
    }

}
