package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepositoryDomainRepository;
import com.drizzlepal.domains.tag.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagInfraDataObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagInfraMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryInfraMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryRelInfraMapper;

import static org.junit.jupiter.api.Assertions.*;

class TagRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TagRepositoryDomainRepository tagRepository;

    @Autowired
    private TagCategoryRepositoryDomainRepository tagCategoryRepository;

    @Autowired
    private TagInfraMapper tagMapper;

    @Autowired
    private TagCategoryInfraMapper tagCategoryMapper;

    @Autowired
    private TagCategoryRelInfraMapper tagCategoryRelMapper;

    @BeforeEach
    void setUp() {
        tagCategoryRelMapper.delete(null);
        tagMapper.delete(null);
        tagCategoryMapper.delete(null);
        tagCategoryRepository.save(
                new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("cat-tag"), "Backend", null, 1, null));
    }

    @Test
    void saveAndFindById_shouldReturnSavedTag() {
        TagDomainAggregate tag = new TagDomainAggregate(new TagIdDomainValueObj("tag-java"), "Java", null, "#fff000",
                "desc", Set.of(new TagCategoryIdDomainValueObj("cat-tag")));
        tag = tagRepository.save(tag);

        Optional<TagDomainAggregate> found = tagRepository.findById(new TagIdDomainValueObj("tag-java"));

        TestIo.input("tagId", "tag-java");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("Java", found.get().getName());
        assertEquals(1, found.get().getCategoryIds().size());
        assertTrue(found.get().getCategoryIds().contains(new TagCategoryIdDomainValueObj("cat-tag")));
        assertNotNull(tag.getCreatedAt());
        assertNotNull(tag.getUpdatedAt());
        assertEquals("operator-1", tag.getCreatedBy());
        assertEquals("operator-1", tag.getUpdatedBy());
    }

    @Test
    void save_shouldPersistOperatorAuditFields() {
        TagDomainAggregate tag = new TagDomainAggregate(new TagIdDomainValueObj("tag-audit"), "Audit", null, "#00ff00",
                null, Set.of(new TagCategoryIdDomainValueObj("cat-tag")));
        tagRepository.save(tag);

        TagInfraDataObj dataObject = tagMapper.selectById("tag-audit");

        TestIo.input("operatorId", "operator-1");
        TestIo.output("createdBy", dataObject.getCreatedBy());
        assertNotNull(dataObject.getCreatedAt());
        assertEquals("operator-1", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getUpdatedBy());
        assertNotNull(dataObject.getUpdatedAt());
    }

    @Test
    void deleteById_shouldPersistDeletedByAndClearCategoryRelations() {
        TagDomainAggregate tag = new TagDomainAggregate(new TagIdDomainValueObj("tag-delete"), "ToDelete", null,
                "#ff0000", null, Set.of(new TagCategoryIdDomainValueObj("cat-tag")));
        tagRepository.save(tag);
        tagRepository.deleteById(new TagIdDomainValueObj("tag-delete"));

        TagInfraDataObj dataObject = tagMapper.selectById("tag-delete");

        TestIo.input("tagId", "tag-delete");
        TestIo.output("deleted", dataObject.getDeleted());
        assertEquals(Boolean.TRUE, dataObject.getDeleted());
        assertEquals("operator-1", dataObject.getDeletedBy());
        assertNotNull(dataObject.getDeletedAt());
        assertTrue(tagRepository.findCategoryIdsByTagId(new TagIdDomainValueObj("tag-delete")).isEmpty());
    }

    @Test
    void findByCategoryId_shouldReturnCategoryTags() {
        tagRepository.save(new TagDomainAggregate(new TagIdDomainValueObj("tag-java"), "Java", null, "#fff000", null,
                Set.of(new TagCategoryIdDomainValueObj("cat-tag"))));
        tagRepository.save(new TagDomainAggregate(new TagIdDomainValueObj("tag-go"), "Go", null, "#00ff00", null,
                Set.of(new TagCategoryIdDomainValueObj("cat-tag"))));

        List<TagDomainAggregate> found = tagRepository.findByCategoryId(new TagCategoryIdDomainValueObj("cat-tag"));

        TestIo.input("categoryId", "cat-tag");
        TestIo.output("count", found.size());
        assertEquals(2, found.size());
    }

    @Test
    void save_shouldSupportMultipleCategories() {
        tagCategoryRepository.save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("cat-tag-2"),
                "Frontend", null, 2, null));
        tagRepository.save(new TagDomainAggregate(new TagIdDomainValueObj("tag-multi"), "Multi", null, "#0000ff", null,
                Set.of(new TagCategoryIdDomainValueObj("cat-tag"), new TagCategoryIdDomainValueObj("cat-tag-2"))));

        Optional<TagDomainAggregate> found = tagRepository.findById(new TagIdDomainValueObj("tag-multi"));

        TestIo.input("tagId", "tag-multi");
        TestIo.output("categoryCount", found.get().getCategoryIds().size());
        assertEquals(2, found.get().getCategoryIds().size());
        assertTrue(tagRepository.existsByAnyCategoryId(new TagCategoryIdDomainValueObj("cat-tag-2")));
    }

}
