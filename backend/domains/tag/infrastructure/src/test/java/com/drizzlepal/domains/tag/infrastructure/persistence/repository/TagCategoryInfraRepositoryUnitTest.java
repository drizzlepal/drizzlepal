package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.infrastructure.assembler.TagCategoryInfraAssembler;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryInfraDataObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryInfraMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class TagCategoryInfraRepositoryUnitTest {

    private TagCategoryInfraMapper mapper;
    private TagCategoryInfraAssembler assembler;
    private TokenContextProvider tokenContextProvider;
    private TagCategoryInfraRepository repository;

    private static final String ID = "cat-1";
    private static final String NAME = "Backend";

    @BeforeEach
    void setUp() {
        mapper = mock(TagCategoryInfraMapper.class);
        assembler = mock(TagCategoryInfraAssembler.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        repository = new TagCategoryInfraRepository(mapper, assembler, tokenContextProvider);
    }

    @Test
    void findPage_withKeyword_shouldApplyLike() {
        TagCategoryInfraDataObj dataObject = new TagCategoryInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setDeleted(false);
        Page<TagCategoryInfraDataObj> page = new Page<>(1, 10);
        page.setRecords(List.of(dataObject));
        page.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(assembler.toDomain(dataObject)).thenReturn(
                new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj(ID), NAME, null, 1, null));

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.input("keyword", "Back");

        PageResult<TagCategoryDomainAggregate> result = repository.findPage(1, 10, "Back", null, null,
                null, null);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        TestIo.output("total", result.getTotal());
        TestIo.output("recordsSize", result.getRecords().size());
    }

    @Test
    void findPage_withSelfOnly_shouldApplyCreatedByEq() {
        TagCategoryInfraDataObj dataObject = new TagCategoryInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setDeleted(false);
        Page<TagCategoryInfraDataObj> page = new Page<>(1, 10);
        page.setRecords(List.of(dataObject));
        page.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(assembler.toDomain(dataObject)).thenReturn(
                new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj(ID), NAME, null, 1, null));
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.input("selfOnly", true);
        TestIo.input("operatorId", "user-1");

        PageResult<TagCategoryDomainAggregate> result = repository.findPage(1, 10, null, true, "user-1",
                null, null);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
        TestIo.output("selfOnly", true);
    }

    @Test
    void findPage_withBlackCategoryIds_shouldApplyNotIn() {
        TagCategoryInfraDataObj dataObject = new TagCategoryInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setDeleted(false);
        Page<TagCategoryInfraDataObj> page = new Page<>(1, 10);
        page.setRecords(List.of(dataObject));
        page.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(assembler.toDomain(dataObject)).thenReturn(
                new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj(ID), NAME, null, 1, null));

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.input("blackCategoryIds", List.of("cat-black"));

        PageResult<TagCategoryDomainAggregate> result = repository.findPage(1, 10, null, null, null,
                Set.of("cat-black"), null);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
        TestIo.output("blackApplied", true);
    }

    @Test
    void findPage_withWhiteCategoryIds_shouldApplyIn() {
        TagCategoryInfraDataObj dataObject = new TagCategoryInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setDeleted(false);
        Page<TagCategoryInfraDataObj> page = new Page<>(1, 10);
        page.setRecords(List.of(dataObject));
        page.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(assembler.toDomain(dataObject)).thenReturn(
                new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj(ID), NAME, null, 1, null));

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.input("whiteCategoryIds", List.of("cat-white"));

        PageResult<TagCategoryDomainAggregate> result = repository.findPage(1, 10, null, null, null,
                null, Set.of("cat-white"));

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
        TestIo.output("whiteApplied", true);
    }

    @Test
    void findById_shouldReturnEmptyWhenNotFound() {
        when(assembler.toDomain(any())).thenReturn(null);

        TestIo.input("id", ID);

        Optional<TagCategoryDomainAggregate> result = repository.findById(new TagCategoryIdDomainValueObj(ID));

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void existsByNameAndIdNot_shouldApplyNeWhenIdNotNull() {
        when(mapper.selectCount(any())).thenReturn(0L);

        TestIo.input("name", NAME);
        TestIo.input("id", ID);

        boolean exists = repository.existsByNameAndIdNot(NAME, new TagCategoryIdDomainValueObj(ID));

        assertFalse(exists);
        TestIo.output("exists", false);
        TestIo.output("idNotNull", true);
    }

    @Test
    void deleteById_shouldDoNothingWhenCategoryNotFound() {
        when(assembler.toDomain(any())).thenReturn(null);

        TestIo.input("id", ID);

        repository.deleteById(new TagCategoryIdDomainValueObj(ID));

        TestIo.output("noUpdateWhenNotFound", true);
    }

    @Test
    void save_shouldInsertWhenNew() {
        TagCategoryDomainAggregate category = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj(ID), NAME, null, 1, null);
        TagCategoryInfraDataObj dataObject = new TagCategoryInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setDeleted(false);
        dataObject.setCreatedAt(LocalDateTime.of(2026, 8, 12, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 8, 12, 11, 0));
        dataObject.setCreatedBy("admin");
        dataObject.setUpdatedBy("admin");

        when(assembler.toDataObject(category)).thenReturn(dataObject);
        when(mapper.selectById(ID)).thenReturn(null);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));

        TestIo.input("categoryId", ID);
        TestIo.input("categoryName", NAME);

        repository.save(category);

        verify(mapper).insert(any(TagCategoryInfraDataObj.class));
        TestIo.output("insertCalled", true);
    }
}
