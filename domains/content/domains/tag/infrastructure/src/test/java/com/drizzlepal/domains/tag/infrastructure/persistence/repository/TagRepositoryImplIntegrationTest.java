package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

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
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagDO;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryRelMapper;

import static org.junit.jupiter.api.Assertions.*;

class TagRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private TagCategoryRepository tagCategoryRepository;

    @Autowired
    private TagMapper tagMapper;

    @Autowired
    private TagCategoryMapper tagCategoryMapper;

    @Autowired
    private TagCategoryRelMapper tagCategoryRelMapper;

    @BeforeEach
    void setUp() {
        tagCategoryRelMapper.delete(null);
        tagMapper.delete(null);
        tagCategoryMapper.delete(null);
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("cat-tag"), "Backend", null, 1, null));
    }

    @Test
    void saveAndFindById_shouldReturnSavedTag() {
        Tag tag = new Tag(new TagId("tag-java"), "Java", null, "#fff000", "desc",
                Set.of(new TagCategoryId("cat-tag")));
        tag = tagRepository.save(tag);

        Optional<Tag> found = tagRepository.findById(new TagId("tag-java"));

        TestIo.input("tagId", "tag-java");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("Java", found.get().getName());
        assertEquals(1, found.get().getCategoryIds().size());
        assertTrue(found.get().getCategoryIds().contains(new TagCategoryId("cat-tag")));
        assertNotNull(tag.getCreatedAt());
        assertNotNull(tag.getUpdatedAt());
        assertEquals("operator-1", tag.getCreatedBy());
        assertEquals("operator-1", tag.getUpdatedBy());
    }

    @Test
    void save_shouldPersistOperatorAuditFields() {
        Tag tag = new Tag(new TagId("tag-audit"), "Audit", null, "#00ff00", null,
                Set.of(new TagCategoryId("cat-tag")));
        tagRepository.save(tag);

        TagDO dataObject = tagMapper.selectById("tag-audit");

        TestIo.input("operatorId", "operator-1");
        TestIo.output("createdBy", dataObject.getCreatedBy());
        assertNotNull(dataObject.getCreatedAt());
        assertEquals("operator-1", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getUpdatedBy());
        assertNotNull(dataObject.getUpdatedAt());
    }

    @Test
    void deleteById_shouldPersistDeletedByAndClearCategoryRelations() {
        Tag tag = new Tag(new TagId("tag-delete"), "ToDelete", null, "#ff0000", null,
                Set.of(new TagCategoryId("cat-tag")));
        tagRepository.save(tag);
        tagRepository.deleteById(new TagId("tag-delete"));

        TagDO dataObject = tagMapper.selectById("tag-delete");

        TestIo.input("tagId", "tag-delete");
        TestIo.output("deleted", dataObject.getDeleted());
        assertEquals(Boolean.TRUE, dataObject.getDeleted());
        assertEquals("operator-1", dataObject.getDeletedBy());
        assertNotNull(dataObject.getDeletedAt());
        assertTrue(tagRepository.findCategoryIdsByTagId(new TagId("tag-delete")).isEmpty());
    }

    @Test
    void findByCategoryId_shouldReturnCategoryTags() {
        tagRepository.save(new Tag(new TagId("tag-java"), "Java", null, "#fff000", null,
                Set.of(new TagCategoryId("cat-tag"))));
        tagRepository.save(new Tag(new TagId("tag-go"), "Go", null, "#00ff00", null,
                Set.of(new TagCategoryId("cat-tag"))));

        List<Tag> found = tagRepository.findByCategoryId(new TagCategoryId("cat-tag"));

        TestIo.input("categoryId", "cat-tag");
        TestIo.output("count", found.size());
        assertEquals(2, found.size());
    }

    @Test
    void save_shouldSupportMultipleCategories() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("cat-tag-2"), "Frontend", null, 2, null));
        tagRepository.save(new Tag(new TagId("tag-multi"), "Multi", null, "#0000ff", null,
                Set.of(new TagCategoryId("cat-tag"), new TagCategoryId("cat-tag-2"))));

        Optional<Tag> found = tagRepository.findById(new TagId("tag-multi"));

        TestIo.input("tagId", "tag-multi");
        TestIo.output("categoryCount", found.get().getCategoryIds().size());
        assertEquals(2, found.get().getCategoryIds().size());
        assertTrue(tagRepository.existsByAnyCategoryId(new TagCategoryId("cat-tag-2")));
    }

}
