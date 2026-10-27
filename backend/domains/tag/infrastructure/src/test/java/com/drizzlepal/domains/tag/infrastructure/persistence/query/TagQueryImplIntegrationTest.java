package com.drizzlepal.domains.tag.infrastructure.persistence.query;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;
import com.drizzlepal.domains.tag.infrastructure.AbstractIntegrationTest;

import static org.junit.jupiter.api.Assertions.*;

class TagQueryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private TagCategoryRepository tagCategoryRepository;

    @Autowired
    private com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagMapper tagMapper;

    @Autowired
    private com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryMapper tagCategoryMapper;

    @Autowired
    private com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryRelMapper tagCategoryRelMapper;

    @BeforeEach
    void setUpData() {
        tagCategoryRelMapper.delete(null);
        tagMapper.delete(null);
        tagCategoryMapper.delete(null);
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("cat-query"), "Backend", null, 1, null));
        tagRepository.save(
                new Tag(new TagId("tag-java"), "Java", null, "#fff000", null, Set.of(new TagCategoryId("cat-query"))));
        tagRepository.save(
                new Tag(new TagId("tag-go"), "Go", null, "#00ff00", null, Set.of(new TagCategoryId("cat-query"))));
    }

    @Test
    void findPage_shouldFilterByKeyword() {
        TagDataScopeResult all = TagDataScopeResult.all("query-user");
        var page = tagRepository.findPage(1, 10, "Ja", new TagCategoryId("cat-query"), all.isSelfOnly(),
                all.getOperatorId(), all.getCategoryWhitelist(), all.getCategoryBlacklist(), all.getTagBlacklist(),
                all.getTagWhitelist());

        TestIo.input("keyword", "Ja");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("Java", page.getRecords().get(0).getName());
    }

    @Test
    void findById_shouldReturnTag() {
        Tag found = tagRepository.findById(new TagId("tag-go")).get();

        TestIo.input("tagId", "tag-go");
        TestIo.output("name", found.getName());
        assertEquals("Go", found.getName());
        assertEquals(1, found.getCategoryIds().size());
    }

}
