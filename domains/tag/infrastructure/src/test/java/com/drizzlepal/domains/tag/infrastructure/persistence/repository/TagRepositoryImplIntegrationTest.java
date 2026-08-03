package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;
import com.drizzlepal.domains.tag.infrastructure.AbstractIntegrationTest;

import static org.junit.jupiter.api.Assertions.*;

class TagRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private TagCategoryRepository tagCategoryRepository;

    @BeforeEach
    void setUpCategory() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("cat-tag"), "Backend", null, 1, null));
    }

    @Test
    void saveAndFindById_shouldReturnSavedTag() {
        Tag tag = new Tag(new TagId("tag-java"), "Java", new TagCategoryId("cat-tag"), "#fff000", "desc");
        tagRepository.save(tag);

        Optional<Tag> found = tagRepository.findById(new TagId("tag-java"));

        TestIo.input("tagId", "tag-java");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("Java", found.get().getName());
    }

    @Test
    void findByCategoryId_shouldReturnCategoryTags() {
        tagRepository.save(new Tag(new TagId("tag-java"), "Java", new TagCategoryId("cat-tag"), "#fff000", null));
        tagRepository.save(new Tag(new TagId("tag-go"), "Go", new TagCategoryId("cat-tag"), "#00ff00", null));

        List<Tag> found = tagRepository.findByCategoryId(new TagCategoryId("cat-tag"));

        TestIo.input("categoryId", "cat-tag");
        TestIo.output("count", found.size());
        assertEquals(2, found.size());
    }

}
