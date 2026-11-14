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
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.PermissionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionResourceRelationInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionResourceInfraMapper;

/**
 * {@link PermissionInfraRepository} 单元测试（Mockito，不依赖数据库）。
 */
class PermissionInfraRepositoryTest {

    private static final String ID = "perm-1";
    private static final String NAME = "权限";
    private static final String RESOURCE_ID = "resource-1";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    private PermissionInfraMapper mapper;
    private PermissionResourceInfraMapper resourceMapper;
    private TokenContextProvider tokenContextProvider;
    private PermissionInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(PermissionInfraMapper.class);
        resourceMapper = mock(PermissionResourceInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        repository = new PermissionInfraRepository(mapper, resourceMapper, tokenContextProvider);
    }

    @Test
    void save_insertsAndReplacesResources() {
        PermissionDomainAggregate perm = new PermissionDomainAggregate(
                new PermissionIdDomainValueObj(ID), NAME,
                Set.of(new ResourceIdDomainValueObj(RESOURCE_ID)));
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("permId", ID);
        repository.save(perm);

        TestIo.output("inserted", true);
        verify(mapper).insert(any(PermissionInfraDataObj.class));
        verify(resourceMapper).deleteByPermissionId(ID);
        verify(resourceMapper).insert(any(PermissionResourceRelationInfraDataObj.class));
    }

    @Test
    void findById_found_mapsWithResources() {
        PermissionInfraDataObj doObj = new PermissionInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        when(mapper.selectById(ID)).thenReturn(doObj);
        when(resourceMapper.selectResourceIdsByPermissionId(ID)).thenReturn(List.of(RESOURCE_ID));

        TestIo.input("id", ID);
        Optional<PermissionDomainAggregate> result = repository.findById(new PermissionIdDomainValueObj(ID));

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        assertEquals(Set.of(new ResourceIdDomainValueObj(RESOURCE_ID)), result.get().getResourceIds());
    }

    @Test
    void findById_notFound() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        assertFalse(repository.findById(new PermissionIdDomainValueObj("missing")).isPresent());

        TestIo.output("present", false);
    }

    @Test
    void findAll_returnsMappedList() {
        PermissionInfraDataObj doObj = new PermissionInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        when(mapper.selectList(any())).thenReturn(List.of(doObj));
        when(resourceMapper.selectResourceIdsByPermissionId(ID)).thenReturn(List.of());

        TestIo.input("invoked", true);
        List<PermissionDomainAggregate> result = repository.findAll();

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void existsByNameAndIdNot_true() {
        when(mapper.selectCount(any())).thenReturn(1L);

        TestIo.input("name", NAME);
        assertTrue(repository.existsByNameAndIdNot(NAME, null));

        TestIo.output("exists", true);
    }

    @Test
    void deleteById_softDeletes() {
        PermissionInfraDataObj doObj = new PermissionInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        when(mapper.selectById(ID)).thenReturn(doObj);
        when(resourceMapper.selectResourceIdsByPermissionId(ID)).thenReturn(List.of());

        TestIo.input("id", ID);
        repository.deleteById(new PermissionIdDomainValueObj(ID));

        TestIo.output("softDeleted", true);
        verify(mapper).updateById(any(PermissionInfraDataObj.class));
    }

    @Test
    void findPage_queries() {
        Page<PermissionInfraDataObj> page = new Page<>(1, 10);
        PermissionInfraDataObj doObj = new PermissionInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        page.setRecords(List.of(doObj));
        page.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(resourceMapper.selectResourceIdsByPermissionId(ID)).thenReturn(List.of());

        TestIo.input("keyword", NAME);
        PageResult<PermissionDomainAggregate> result = repository.findPage(1, 10, NAME);

        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
    }
}
