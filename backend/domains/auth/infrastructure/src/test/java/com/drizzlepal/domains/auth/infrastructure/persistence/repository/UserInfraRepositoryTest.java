package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserRoleRelationInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleInfraMapper;

/**
 * {@link UserInfraRepository} 单元测试（Mockito，不依赖数据库）：保存/查询/存在性/删除/分页/按ID批量查
 * 用户的正常与空结果分支。
 */
class UserInfraRepositoryTest {

    private static final String ID = "user-1";
    private static final String USERNAME = "alice";
    private static final String ROLE_ID = "role-1";

    private UserInfraMapper userMapper;
    private UserRoleInfraMapper userRoleMapper;
    private TokenContextProvider tokenContextProvider;
    private UserInfraRepository repository;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserInfraMapper.class);
        userRoleMapper = mock(UserRoleInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        repository = new UserInfraRepository(userMapper, userRoleMapper, tokenContextProvider);
    }

    @Test
    void save_new_insertsAndRoles() {
        UserDomainAggregate user = new UserDomainAggregate(
                new UserIdDomainValueObj(ID), USERNAME, new PasswordDomainValueObj("encoded"),
                "alice@example.com", "13000000000",
                Set.of(new RoleIdDomainValueObj(ROLE_ID)), UserStatusDomainEnum.ACTIVE);
        when(userMapper.selectById(ID)).thenReturn(null);

        TestIo.input("userId", ID);
        TestIo.input("username", USERNAME);
        repository.save(user);

        TestIo.output("inserted", true);
        verify(userMapper).insert(any(UserInfraDataObj.class));
        verify(userRoleMapper).deleteByUserId(ID);
        verify(userRoleMapper).insert(any(UserRoleRelationInfraDataObj.class));
    }

    @Test
    void findById_found_mapsWithRoles() {
        UserInfraDataObj doObj = new UserInfraDataObj();
        doObj.setId(ID);
        doObj.setUsername(USERNAME);
        doObj.setStatus(UserStatusDomainEnum.ACTIVE.name());
        when(userMapper.selectById(ID)).thenReturn(doObj);
        when(userRoleMapper.selectRoleIdsByUserId(ID)).thenReturn(List.of(ROLE_ID));

        TestIo.input("id", ID);
        Optional<UserDomainAggregate> result = repository.findById(new UserIdDomainValueObj(ID));

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        assertEquals(Set.of(new RoleIdDomainValueObj(ROLE_ID)), result.get().getRoleIds());
    }

    @Test
    void findById_notFound() {
        when(userMapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        assertFalse(repository.findById(new UserIdDomainValueObj("missing")).isPresent());

        TestIo.output("present", false);
    }

    @Test
    void findByUsernameOrId_found() {
        UserInfraDataObj doObj = new UserInfraDataObj();
        doObj.setId(ID);
        doObj.setUsername(USERNAME);
        doObj.setStatus(UserStatusDomainEnum.ACTIVE.name());
        doObj.setDeleted(false);
        when(userMapper.selectByUsernameOrId(USERNAME)).thenReturn(doObj);
        when(userRoleMapper.selectRoleIdsByUserId(ID)).thenReturn(List.of());

        TestIo.input("identifier", USERNAME);
        Optional<UserDomainAggregate> result = repository.findByUsernameOrId(USERNAME);

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
    }

    @Test
    void findByUsernameOrId_deleted_returnsEmpty() {
        UserInfraDataObj doObj = new UserInfraDataObj();
        doObj.setId(ID);
        doObj.setUsername(USERNAME);
        doObj.setDeleted(true);
        when(userMapper.selectByUsernameOrId(USERNAME)).thenReturn(doObj);

        TestIo.input("identifier", USERNAME);
        assertFalse(repository.findByUsernameOrId(USERNAME).isPresent());

        TestIo.output("present", false);
    }

    @Test
    void existsByUsername_true() {
        when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        TestIo.input("username", USERNAME);
        assertTrue(repository.existsByUsername(USERNAME));

        TestIo.output("exists", true);
    }

    @Test
    void existsByUsername_false() {
        when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        TestIo.input("username", "missing");
        assertFalse(repository.existsByUsername("missing"));

        TestIo.output("exists", false);
    }

    @Test
    void deleteById_found_softDeletes() {
        UserInfraDataObj doObj = new UserInfraDataObj();
        doObj.setId(ID);
        doObj.setUsername(USERNAME);
        doObj.setStatus(UserStatusDomainEnum.ACTIVE.name());
        doObj.setDeleted(false);
        when(userMapper.selectById(ID)).thenReturn(doObj);
        when(userRoleMapper.selectRoleIdsByUserId(ID)).thenReturn(List.of());

        TestIo.input("id", ID);
        repository.deleteById(new UserIdDomainValueObj(ID));

        TestIo.output("softDeleted", true);
        verify(userMapper).updateById(any(UserInfraDataObj.class));
    }

    @Test
    void deleteById_notFound_noOp() {
        when(userMapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        repository.deleteById(new UserIdDomainValueObj("missing"));

        TestIo.output("softDeleted", false);
        verify(userMapper, never()).updateById(any(UserInfraDataObj.class));
    }

    @Test
    void findPage_withKeyword_queries() {
        Page<UserInfraDataObj> page = new Page<>(1, 10);
        UserInfraDataObj doObj = new UserInfraDataObj();
        doObj.setId(ID);
        doObj.setUsername(USERNAME);
        doObj.setStatus(UserStatusDomainEnum.ACTIVE.name());
        doObj.setDeleted(false);
        page.setRecords(List.of(doObj));
        page.setTotal(1L);
        when(userMapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(userRoleMapper.selectRoleIdsByUserId(ID)).thenReturn(List.of());

        TestIo.input("keyword", USERNAME);
        PageResult<UserDomainAggregate> result = repository.findPage(1, 10, USERNAME);

        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
    }

    @Test
    void findPage_withoutKeyword_queries() {
        Page<UserInfraDataObj> page = new Page<>(1, 10);
        page.setRecords(List.of());
        page.setTotal(0L);
        when(userMapper.selectPage(any(Page.class), any())).thenReturn(page);

        TestIo.input("keyword", "null");
        PageResult<UserDomainAggregate> result = repository.findPage(1, 10, null);

        TestIo.output("total", result.getTotal());
        assertEquals(0, result.getTotal());
    }

    @Test
    void findByIds_returnsMappedList() {
        UserInfraDataObj doObj = new UserInfraDataObj();
        doObj.setId(ID);
        doObj.setUsername(USERNAME);
        doObj.setStatus(UserStatusDomainEnum.ACTIVE.name());
        doObj.setDeleted(false);
        when(userMapper.selectList(any())).thenReturn(List.of(doObj));

        TestIo.input("idCount", 1);
        List<UserDomainAggregate> result = repository.findByIds(List.of(ID));

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void findByIds_empty_returnsEmptyList() {
        TestIo.input("idCount", 0);
        assertTrue(repository.findByIds(List.of()).isEmpty());
        assertTrue(repository.findByIds(null).isEmpty());

        TestIo.output("size", 0);
    }
}
