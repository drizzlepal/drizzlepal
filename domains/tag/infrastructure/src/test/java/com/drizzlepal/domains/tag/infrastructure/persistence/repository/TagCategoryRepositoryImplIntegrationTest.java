package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.infrastructure.AbstractIntegrationTest;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TagCategoryRepository tagCategoryRepository;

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
    void deleteById_shouldHideCategoryFromReads() {
        TagCategory category = new TagCategory(new TagCategoryId("cat-delete"), "ToDelete", null, 2, null);
        tagCategoryRepository.save(category);
        tagCategoryRepository.deleteById(new TagCategoryId("cat-delete"));

        Optional<TagCategory> found = tagCategoryRepository.findById(new TagCategoryId("cat-delete"));

        TestIo.input("categoryId", "cat-delete");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isEmpty());
    }

}
