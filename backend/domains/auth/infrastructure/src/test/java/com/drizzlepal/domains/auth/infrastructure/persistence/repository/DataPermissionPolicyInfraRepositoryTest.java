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

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicyDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyScopeValueInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyScopeValueInfraMapper;

/**
 * {@link DataPermissionPolicyInfraRepository} 单元测试（Mockito，不依赖数据库）：保存/查询/删除/
 * 分页数据权限策略及其范围值的正常与空结果分支。
 */
class DataPermissionPolicyInfraRepositoryTest {

    private static final String POLICY_ID = "policy-1";
    private static final String ROLE_ID = "role-1";
    private static final String RESOURCE_ID = "resource-1";
    private static final String SCOPE_VALUE = "tag-1";

    private DataPermissionPolicyInfraMapper mapper;
    private DataPermissionPolicyScopeValueInfraMapper scopeValueMapper;
    private TokenContextProvider tokenContextProvider;
    private DataPermissionPolicyInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(DataPermissionPolicyInfraMapper.class);
        scopeValueMapper = mock(DataPermissionPolicyScopeValueInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        repository = new DataPermissionPolicyInfraRepository(mapper, tokenContextProvider, scopeValueMapper);
    }

    @Test
    void save_new_insertsWithoutScopeValues() {
        // ALL 类型不携带 scopeValues
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj(POLICY_ID),
                new RoleIdDomainValueObj(ROLE_ID),
                new ResourceIdDomainValueObj(RESOURCE_ID),
                DataScopeTypeDomainEnum.ALL);
        when(mapper.selectById(POLICY_ID)).thenReturn(null);

        TestIo.input("policyId", POLICY_ID);
        TestIo.input("roleId", ROLE_ID);
        repository.save(policy);

        TestIo.output("inserted", true);
        verify(mapper).insert(any(DataPermissionPolicyInfraDataObj.class));
        verify(mapper, never()).updateById(any(DataPermissionPolicyInfraDataObj.class));
        // replaceScopeValues 总是先执行 delete；scopeValues 为空时不执行 insert
        verify(scopeValueMapper).delete(any());
        verify(scopeValueMapper, never()).insert(any(DataPermissionPolicyScopeValueInfraDataObj.class));
    }

    @Test
    void save_new_withScopeValues_insertsAndReplaces() {
        // TAG_ID_WHITELIST 类型携带 scopeValues
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj(POLICY_ID),
                new RoleIdDomainValueObj(ROLE_ID),
                new ResourceIdDomainValueObj(RESOURCE_ID),
                DataScopeTypeDomainEnum.TAG_ID_WHITELIST, List.of(SCOPE_VALUE));
        when(mapper.selectById(POLICY_ID)).thenReturn(null);

        TestIo.input("policyId", POLICY_ID);
        TestIo.input("scopeType", "TAG_ID_WHITELIST");
        repository.save(policy);

        TestIo.output("inserted", true);
        verify(mapper).insert(any(DataPermissionPolicyInfraDataObj.class));
        verify(scopeValueMapper).delete(any());
        verify(scopeValueMapper).insert(any(DataPermissionPolicyScopeValueInfraDataObj.class));
    }

    @Test
    void save_existing_updatesAndReplacesScopeValues() {
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj(POLICY_ID),
                new RoleIdDomainValueObj(ROLE_ID),
                new ResourceIdDomainValueObj(RESOURCE_ID),
                DataScopeTypeDomainEnum.TAG_ID_WHITELIST, List.of(SCOPE_VALUE));
        DataPermissionPolicyInfraDataObj existed = new DataPermissionPolicyInfraDataObj();
        existed.setId(POLICY_ID);
        existed.setDeleted(false);
        when(mapper.selectById(POLICY_ID)).thenReturn(existed);

        TestIo.input("policyId", POLICY_ID);
        repository.save(policy);

        TestIo.output("updated", true);
        verify(mapper).updateById(any(DataPermissionPolicyInfraDataObj.class));
        verify(scopeValueMapper).delete(any());
        verify(scopeValueMapper).insert(any(DataPermissionPolicyScopeValueInfraDataObj.class));
    }

    @Test
    void saveAll_savesMultiple() {
        DataPermissionPolicyDomainAggregate policy1 = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj(POLICY_ID),
                new RoleIdDomainValueObj(ROLE_ID),
                new ResourceIdDomainValueObj(RESOURCE_ID),
                DataScopeTypeDomainEnum.ALL);
        DataPermissionPolicyDomainAggregate policy2 = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("policy-2"),
                new RoleIdDomainValueObj(ROLE_ID),
                new ResourceIdDomainValueObj(RESOURCE_ID),
                DataScopeTypeDomainEnum.ALL);
        when(mapper.selectById(any(String.class))).thenReturn(null);

        TestIo.input("policyCount", 2);
        List<DataPermissionPolicyDomainAggregate> result = repository.saveAll(List.of(policy1, policy2));

        TestIo.output("savedCount", result.size());
        assertEquals(2, result.size());
        verify(mapper, times(2)).insert(any(DataPermissionPolicyInfraDataObj.class));
    }

    @Test
    void findById_found_mapsWithScopeValues() {
        DataPermissionPolicyInfraDataObj doObj = new DataPermissionPolicyInfraDataObj();
        doObj.setId(POLICY_ID);
        doObj.setRoleId(ROLE_ID);
        doObj.setResourceId(RESOURCE_ID);
        doObj.setScopeType(DataScopeTypeDomainEnum.TAG_ID_WHITELIST.name());
        when(mapper.selectById(POLICY_ID)).thenReturn(doObj);
        DataPermissionPolicyScopeValueInfraDataObj valueDO = new DataPermissionPolicyScopeValueInfraDataObj();
        valueDO.setValue(SCOPE_VALUE);
        when(scopeValueMapper.selectByPolicyId(POLICY_ID)).thenReturn(List.of(valueDO));

        TestIo.input("policyId", POLICY_ID);
        Optional<DataPermissionPolicyDomainAggregate> result =
                repository.findById(new DataPermissionPolicyIdDomainValueObj(POLICY_ID));

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(POLICY_ID, result.get().getId().getValue());
        assertEquals(List.of(SCOPE_VALUE), result.get().getScopeValues());
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(mapper.selectById(POLICY_ID)).thenReturn(null);

        TestIo.input("policyId", "missing");
        assertFalse(repository.findById(new DataPermissionPolicyIdDomainValueObj("missing")).isPresent());

        TestIo.output("present", false);
    }

    @Test
    void findByRoleIdsAndResourceId_returnsMappedList() {
        DataPermissionPolicyInfraDataObj doObj = new DataPermissionPolicyInfraDataObj();
        doObj.setId(POLICY_ID);
        doObj.setRoleId(ROLE_ID);
        doObj.setResourceId(RESOURCE_ID);
        doObj.setScopeType(DataScopeTypeDomainEnum.ALL.name());
        when(mapper.selectByRoleIdsAndResourceId(List.of(ROLE_ID), RESOURCE_ID)).thenReturn(List.of(doObj));
        when(scopeValueMapper.selectByPolicyIds(List.of(POLICY_ID))).thenReturn(List.of());

        TestIo.input("roleId", ROLE_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        List<DataPermissionPolicyDomainAggregate> result =
                repository.findByRoleIdsAndResourceId(Set.of(new RoleIdDomainValueObj(ROLE_ID)),
                        new ResourceIdDomainValueObj(RESOURCE_ID));

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void findByRoleIdsAndResourceId_empty_returnsEmptyList() {
        when(mapper.selectByRoleIdsAndResourceId(List.of(ROLE_ID), RESOURCE_ID)).thenReturn(List.of());

        TestIo.input("roleId", ROLE_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        assertTrue(repository.findByRoleIdsAndResourceId(Set.of(new RoleIdDomainValueObj(ROLE_ID)),
                new ResourceIdDomainValueObj(RESOURCE_ID)).isEmpty());

        TestIo.output("size", 0);
    }

    @Test
    void findByScopeTypeAndValue_returnsMappedList() {
        DataPermissionPolicyInfraDataObj doObj = new DataPermissionPolicyInfraDataObj();
        doObj.setId(POLICY_ID);
        doObj.setRoleId(ROLE_ID);
        doObj.setResourceId(RESOURCE_ID);
        doObj.setScopeType(DataScopeTypeDomainEnum.ALL.name());
        when(mapper.selectByScopeTypeAndValue(DataScopeTypeDomainEnum.ALL.name(), SCOPE_VALUE))
                .thenReturn(List.of(doObj));
        when(scopeValueMapper.selectByPolicyIds(List.of(POLICY_ID))).thenReturn(List.of());

        TestIo.input("scopeType", DataScopeTypeDomainEnum.ALL.name());
        TestIo.input("scopeValue", SCOPE_VALUE);
        List<DataPermissionPolicyDomainAggregate> result =
                repository.findByScopeTypeAndValue(DataScopeTypeDomainEnum.ALL.name(), SCOPE_VALUE);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void findByScopeTypeAndValue_empty_returnsEmptyList() {
        when(mapper.selectByScopeTypeAndValue(DataScopeTypeDomainEnum.ALL.name(), SCOPE_VALUE))
                .thenReturn(List.of());

        TestIo.input("scopeType", DataScopeTypeDomainEnum.ALL.name());
        TestIo.input("scopeValue", SCOPE_VALUE);
        assertTrue(repository.findByScopeTypeAndValue(DataScopeTypeDomainEnum.ALL.name(), SCOPE_VALUE).isEmpty());

        TestIo.output("size", 0);
    }

    @Test
    void deleteById_found_softDeletes() {
        DataPermissionPolicyInfraDataObj doObj = new DataPermissionPolicyInfraDataObj();
        doObj.setId(POLICY_ID);
        doObj.setRoleId(ROLE_ID);
        doObj.setResourceId(RESOURCE_ID);
        doObj.setScopeType(DataScopeTypeDomainEnum.ALL.name());
        doObj.setDeleted(false);
        when(mapper.selectById(POLICY_ID)).thenReturn(doObj);
        when(scopeValueMapper.selectByPolicyId(POLICY_ID)).thenReturn(List.of());

        TestIo.input("policyId", POLICY_ID);
        repository.deleteById(new DataPermissionPolicyIdDomainValueObj(POLICY_ID));

        TestIo.output("softDeleted", true);
        verify(mapper).updateById(any(DataPermissionPolicyInfraDataObj.class));
    }

    @Test
    void deleteById_notFound_noOp() {
        when(mapper.selectById(POLICY_ID)).thenReturn(null);

        TestIo.input("policyId", "missing");
        repository.deleteById(new DataPermissionPolicyIdDomainValueObj("missing"));

        TestIo.output("softDeleted", false);
        verify(mapper, never()).updateById(any(DataPermissionPolicyInfraDataObj.class));
    }

    @Test
    void findPage_queries() {
        Page<DataPermissionPolicyInfraDataObj> page = new Page<>(1, 10);
        DataPermissionPolicyInfraDataObj doObj = new DataPermissionPolicyInfraDataObj();
        doObj.setId(POLICY_ID);
        doObj.setRoleId(ROLE_ID);
        doObj.setResourceId(RESOURCE_ID);
        doObj.setScopeType(DataScopeTypeDomainEnum.ALL.name());
        page.setRecords(List.of(doObj));
        page.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(scopeValueMapper.selectByPolicyIds(List.of(POLICY_ID))).thenReturn(List.of());

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        PageResult<DataPermissionPolicyDomainAggregate> result = repository.findPage(1, 10, null, null);

        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
    }
}
