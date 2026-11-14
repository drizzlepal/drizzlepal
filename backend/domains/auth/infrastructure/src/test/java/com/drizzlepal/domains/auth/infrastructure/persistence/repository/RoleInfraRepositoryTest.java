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
import com.drizzlepal.domains.auth.domain.model.aggregate.RoleDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RoleInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RolePermissionRelationInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RoleInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RolePermissionInfraMapper;

/**
 * {@link RoleInfraRepository} 单元测试（Mockito，不依赖数据库）。
 */
class RoleInfraRepositoryTest {

    private static final String ID = "role-1";
    private static final String NAME = "角色";
    private static final String PERMISSION_ID = "perm-1";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    private RoleInfraMapper mapper;
    private RolePermissionInfraMapper permissionMapper;
    private TokenContextProvider tokenContextProvider;
    private RoleInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(RoleInfraMapper.class);
        permissionMapper = mock(RolePermissionInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        repository = new RoleInfraRepository(mapper, permissionMapper, tokenContextProvider);
    }

    @Test
    void save_insertsAndReplacesPermissions() {
        RoleDomainAggregate role = new RoleDomainAggregate(
                new RoleIdDomainValueObj(ID), NAME, RoleStatusDomainEnum.ACTIVE,
                Set.of(new PermissionIdDomainValueObj(PERMISSION_ID)));
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("roleId", ID);
        repository.save(role);

        TestIo.output("inserted", true);
        verify(mapper).insert(any(RoleInfraDataObj.class));
        verify(permissionMapper).deleteByRoleId(ID);
        verify(permissionMapper).insert(any(RolePermissionRelationInfraDataObj.class));
    }

    @Test
    void findById_found_mapsWithPermissions() {
        RoleInfraDataObj doObj = new RoleInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setStatus(RoleStatusDomainEnum.ACTIVE.name());
        when(mapper.selectById(ID)).thenReturn(doObj);
        when(permissionMapper.selectPermissionIdsByRoleId(ID)).thenReturn(List.of(PERMISSION_ID));

        TestIo.input("id", ID);
        Optional<RoleDomainAggregate> result = repository.findById(new RoleIdDomainValueObj(ID));

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        assertEquals(Set.of(new PermissionIdDomainValueObj(PERMISSION_ID)), result.get().getPermissionIds());
    }

    @Test
    void findById_notFound() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        assertFalse(repository.findById(new RoleIdDomainValueObj("missing")).isPresent());

        TestIo.output("present", false);
    }

    @Test
    void findAll_returnsMappedList() {
        RoleInfraDataObj doObj = new RoleInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setStatus(RoleStatusDomainEnum.ACTIVE.name());
        when(mapper.selectList(any())).thenReturn(List.of(doObj));
        when(permissionMapper.selectPermissionIdsByRoleId(ID)).thenReturn(List.of());

        TestIo.input("invoked", true);
        List<RoleDomainAggregate> result = repository.findAll();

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
        RoleInfraDataObj doObj = new RoleInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setStatus(RoleStatusDomainEnum.ACTIVE.name());
        when(mapper.selectById(ID)).thenReturn(doObj);
        when(permissionMapper.selectPermissionIdsByRoleId(ID)).thenReturn(List.of());

        TestIo.input("id", ID);
        repository.deleteById(new RoleIdDomainValueObj(ID));

        TestIo.output("softDeleted", true);
        verify(mapper).updateById(any(RoleInfraDataObj.class));
    }

    @Test
    void findPage_queries() {
        Page<RoleInfraDataObj> page = new Page<>(1, 10);
        RoleInfraDataObj doObj = new RoleInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setStatus(RoleStatusDomainEnum.ACTIVE.name());
        page.setRecords(List.of(doObj));
        page.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(permissionMapper.selectPermissionIdsByRoleId(ID)).thenReturn(List.of());

        TestIo.input("keyword", NAME);
        PageResult<RoleDomainAggregate> result = repository.findPage(1, 10, NAME);

        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
    }
}
