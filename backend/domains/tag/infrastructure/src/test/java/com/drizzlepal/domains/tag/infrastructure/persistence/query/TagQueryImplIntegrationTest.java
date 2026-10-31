package com.drizzlepal.domains.tag.infrastructure.persistence.query;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.dto.TagDataScopeAppDto;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepositoryDomainRepository;
import com.drizzlepal.domains.tag.infrastructure.AbstractIntegrationTest;

import static org.junit.jupiter.api.Assertions.*;

class TagQueryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TagRepositoryDomainRepository tagRepository;

    @Autowired
    private TagCategoryRepositoryDomainRepository tagCategoryRepository;

    @Autowired
    private com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagInfraMapper tagMapper;

    @Autowired
    private com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryInfraMapper tagCategoryMapper;

    @Autowired
    private com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryRelInfraMapper tagCategoryRelMapper;

    @BeforeEach
    void setUpData() {
        tagCategoryRelMapper.delete(null);
        tagMapper.delete(null);
        tagCategoryMapper.delete(null);
        tagCategoryRepository.save(
                new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("cat-query"), "Backend", null, 1, null));
        tagRepository.save(new TagDomainAggregate(new TagIdDomainValueObj("tag-java"), "Java", null, "#fff000", null,
                Set.of(new TagCategoryIdDomainValueObj("cat-query"))));
        tagRepository.save(new TagDomainAggregate(new TagIdDomainValueObj("tag-go"), "Go", null, "#00ff00", null,
                Set.of(new TagCategoryIdDomainValueObj("cat-query"))));
    }

    @Test
    void findPage_shouldFilterByKeyword() {
        TagDataScopeAppDto all = TagDataScopeAppDto.all("query-user");
        var page = tagRepository.findPage(1, 10, "Ja", new TagCategoryIdDomainValueObj("cat-query"), all.isSelfOnly(),
                all.getOperatorId(), all.getCategoryWhitelist(), all.getCategoryBlacklist(), all.getTagBlacklist(),
                all.getTagWhitelist());

        TestIo.input("keyword", "Ja");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("Java", page.getRecords().get(0).getName());
    }

    @Test
    void findById_shouldReturnTag() {
        TagDomainAggregate found = tagRepository.findById(new TagIdDomainValueObj("tag-go")).get();

        TestIo.input("tagId", "tag-go");
        TestIo.output("name", found.getName());
        assertEquals("Go", found.getName());
        assertEquals(1, found.getCategoryIds().size());
    }

}
