package com.drizzlepal.domains.tag.infrastructure.persistence.query;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.tag.application.query.TagQuery;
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
    private TagQuery tagQuery;

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private TagCategoryRepository tagCategoryRepository;

    @Autowired
    private com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagMapper tagMapper;

    @Autowired
    private com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryMapper tagCategoryMapper;

    @BeforeEach
    void setUpData() {
        tagMapper.delete(null);
        tagCategoryMapper.delete(null);
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("cat-query"), "Backend", null, 1, null));
        tagRepository.save(new Tag(new TagId("tag-java"), "Java", new TagCategoryId("cat-query"), "#fff000", null));
        tagRepository.save(new Tag(new TagId("tag-go"), "Go", new TagCategoryId("cat-query"), "#00ff00", null));
    }

    @Test
    void findPage_shouldFilterByKeyword() {
        var page = tagQuery.findPage(1, 10, "Ja", new TagCategoryId("cat-query"), TagDataScopeResult.all("query-user"));

        TestIo.input("keyword", "Ja");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("Java", page.getRecords().get(0).getName());
    }

    @Test
    void findById_shouldReturnTag() {
        Tag found = tagQuery.findById(new TagId("tag-go"));

        TestIo.input("tagId", "tag-go");
        TestIo.output("name", found.getName());
        assertEquals("Go", found.getName());
    }

}
