package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.ResourceDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceInfraMapper;

/**
 * {@link ResourceInfraRepository} 单元测试（Mockito，不依赖数据库）：保存/查询/删除/分页资源的
 * 正常与空结果分支。
 */
class ResourceInfraRepositoryTest {

    private static final String ID = "resource-1";
    private static final String NAME = "用户管理";

    private ResourceInfraMapper mapper;
    private TokenContextProvider tokenContextProvider;
    private ResourceInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(ResourceInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        repository = new ResourceInfraRepository(mapper, tokenContextProvider);
    }

    @Test
    void save_new_inserts() {
        ResourceDomainAggregate resource = new ResourceDomainAggregate(
                new ResourceIdDomainValueObj(ID), ResourceTypeDomainEnum.API, NAME);
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("resourceId", ID);
        repository.save(resource);

        TestIo.output("inserted", true);
        verify(mapper).insert(any(ResourceInfraDataObj.class));
        verify(mapper, never()).updateById(any(ResourceInfraDataObj.class));
    }

    @Test
    void findById_found() {
        ResourceInfraDataObj doObj = new ResourceInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setType(ResourceTypeDomainEnum.API.name());
        when(mapper.selectById(ID)).thenReturn(doObj);

        TestIo.input("id", ID);
        Optional<ResourceDomainAggregate> result = repository.findById(new ResourceIdDomainValueObj(ID));

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        assertEquals(NAME, result.get().getName());
    }

    @Test
    void findById_notFound() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        assertFalse(repository.findById(new ResourceIdDomainValueObj("missing")).isPresent());

        TestIo.output("present", false);
    }

    @Test
    void findAll_returnsMappedList() {
        ResourceInfraDataObj doObj = new ResourceInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setType(ResourceTypeDomainEnum.API.name());
        when(mapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(doObj));

        TestIo.input("invoked", true);
        List<ResourceDomainAggregate> result = repository.findAll();

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void deleteById_found_softDeletes() {
        ResourceInfraDataObj doObj = new ResourceInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setType(ResourceTypeDomainEnum.API.name());
        doObj.setDeleted(false);
        when(mapper.selectById(ID)).thenReturn(doObj);

        TestIo.input("id", ID);
        repository.deleteById(new ResourceIdDomainValueObj(ID));

        TestIo.output("softDeleted", true);
        verify(mapper).updateById(any(ResourceInfraDataObj.class));
    }

    @Test
    void deleteById_notFound_noOp() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        repository.deleteById(new ResourceIdDomainValueObj("missing"));

        TestIo.output("softDeleted", false);
        verify(mapper, never()).updateById(any(ResourceInfraDataObj.class));
    }

    @Test
    void findPage_withKeyword_queries() {
        Page<ResourceInfraDataObj> page = new Page<>(1, 10);
        ResourceInfraDataObj doObj = new ResourceInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setType(ResourceTypeDomainEnum.API.name());
        page.setRecords(List.of(doObj));
        page.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);

        TestIo.input("keyword", NAME);
        PageResult<ResourceDomainAggregate> result = repository.findPage(1, 10, NAME);

        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
    }

    @Test
    void findPage_withoutKeyword_queries() {
        Page<ResourceInfraDataObj> page = new Page<>(1, 10);
        page.setRecords(List.of());
        page.setTotal(0L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);

        TestIo.input("keyword", "null");
        PageResult<ResourceDomainAggregate> result = repository.findPage(1, 10, null);

        TestIo.output("total", result.getTotal());
        assertEquals(0, result.getTotal());
    }
}
