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
import static org.mockito.Mockito.*;

class TagCategoryInfraRepositoryBranchTest {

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
    void findById_shouldReturnPresentWhenFound() {
        TagCategoryInfraDataObj dataObject = new TagCategoryInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setDeleted(false);
        TagCategoryDomainAggregate aggregate = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj(ID), NAME, null, 1, null);
        when(mapper.selectById(ID)).thenReturn(dataObject);
        when(assembler.toDomain(dataObject)).thenReturn(aggregate);

        TestIo.input("id", ID);

        Optional<TagCategoryDomainAggregate> result = repository.findById(new TagCategoryIdDomainValueObj(ID));

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        TestIo.output("found", true);
    }

    @Test
    void save_shouldUpdateWhenExists() {
        TagCategoryDomainAggregate category = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj(ID), NAME, null, 1, null);
        TagCategoryInfraDataObj existed = new TagCategoryInfraDataObj();
        existed.setId(ID);
        existed.setName(NAME);
        existed.setDeleted(false);
        TagCategoryInfraDataObj current = new TagCategoryInfraDataObj();
        current.setId(ID);
        current.setName(NAME);
        current.setDeleted(false);
        current.setCreatedAt(LocalDateTime.of(2026, 8, 12, 10, 0));
        current.setUpdatedAt(LocalDateTime.of(2026, 8, 12, 11, 0));
        when(assembler.toDataObject(category)).thenReturn(current);
        when(mapper.selectById(ID)).thenReturn(existed);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));

        TestIo.input("categoryId", ID);
        TestIo.input("categoryName", NAME);

        repository.save(category);

        verify(mapper).updateById(any(TagCategoryInfraDataObj.class));
        TestIo.output("updateCalled", true);
    }

    @Test
    void findPage_withAllNullScope_shouldSkipAllScopeBranches() {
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
        TestIo.input("keyword", null);

        PageResult<TagCategoryDomainAggregate> result = repository.findPage(1, 10, null, null, null, null, null);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
        TestIo.output("allNullScope", true);
    }
}
