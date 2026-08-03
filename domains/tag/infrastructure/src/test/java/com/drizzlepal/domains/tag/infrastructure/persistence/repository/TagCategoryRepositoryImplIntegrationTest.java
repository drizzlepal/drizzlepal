package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryDO;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryMapper;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TagCategoryRepository tagCategoryRepository;

    @Autowired
    private TagCategoryMapper tagCategoryMapper;

    @Test
    void saveAndFindById_shouldReturnSavedCategory() {
        TagCategory category = new TagCategory(new TagCategoryId("cat-root"), "Backend", null, 1, "desc");
        tagCategoryRepository.save(category);

        Optional<TagCategory> found = tagCategoryRepository.findById(new TagCategoryId("cat-root"));

        TestIo.input("categoryId", "cat-root");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("Backend", found.get().getName());
    }

    @Test
    void save_shouldPersistOperatorAuditFields() {
        TagCategory category = new TagCategory(new TagCategoryId("cat-audit"), "Audit", null, 3, null);
        tagCategoryRepository.save(category);

        TagCategoryDO dataObject = tagCategoryMapper.selectById("cat-audit");

        TestIo.input("operatorId", "operator-1");
        TestIo.output("createdBy", dataObject.getCreatedBy());
        assertNotNull(dataObject.getCreatedAt());
        assertEquals("operator-1", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getUpdatedBy());
        assertNotNull(dataObject.getUpdatedAt());
    }

    @Test
    void deleteById_shouldHideCategoryFromReadsAndPersistDeletedBy() {
        TagCategory category = new TagCategory(new TagCategoryId("cat-delete"), "ToDelete", null, 2, null);
        tagCategoryRepository.save(category);
        tagCategoryRepository.deleteById(new TagCategoryId("cat-delete"));

        Optional<TagCategory> found = tagCategoryRepository.findById(new TagCategoryId("cat-delete"));
        TagCategoryDO dataObject = tagCategoryMapper.selectById("cat-delete");

        TestIo.input("categoryId", "cat-delete");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isEmpty());
        assertEquals(Boolean.TRUE, dataObject.getDeleted());
        assertEquals("operator-1", dataObject.getDeletedBy());
        assertNotNull(dataObject.getDeletedAt());
    }

}
