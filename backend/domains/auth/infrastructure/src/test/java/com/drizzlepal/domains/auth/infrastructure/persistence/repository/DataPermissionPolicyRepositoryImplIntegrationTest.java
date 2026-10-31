package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenContext;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicyDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyInfraMapper;

class DataPermissionPolicyRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    private static final String SEEDED_ROLE_ID = "super.admin";

    private static final String SEEDED_RESOURCE_ID = "api.admin.tags.page";

    @Autowired
    private DataPermissionPolicyInfraRepository dataPermissionPolicyRepository;

    @Autowired
    private DataPermissionPolicyInfraMapper dataPermissionPolicyMapper;

    @BeforeEach
    void setUp() {
        dataPermissionPolicyMapper.deleteById("test-data-policy-1");
        dataPermissionPolicyMapper.deleteById("test-data-policy-2");
        dataPermissionPolicyMapper.deleteById("test-data-policy-3");
    }

    @Test
    void saveAndFindById_shouldPersistScopeValues() {
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("test-data-policy-1"),
                new RoleIdDomainValueObj(SEEDED_ROLE_ID), new ResourceIdDomainValueObj(SEEDED_RESOURCE_ID),
                DataScopeTypeDomainEnum.TAG_ID_WHITELIST, List.of("tag-1", "tag-2"));
        dataPermissionPolicyRepository.save(policy);

        DataPermissionPolicyDomainAggregate found = dataPermissionPolicyRepository
                .findById(new DataPermissionPolicyIdDomainValueObj("test-data-policy-1")).orElseThrow();

        TestIo.input("policyId", "test-data-policy-1");
        TestIo.output("scopeType", found.getScopeType().name());
        TestIo.output("scopeValues", found.getScopeValues());
        assertEquals(DataScopeTypeDomainEnum.TAG_ID_WHITELIST, found.getScopeType());
        assertEquals(List.of("tag-1", "tag-2"), found.getScopeValues());
    }

    @Test
    void findByRoleIdsAndResourceId_shouldReturnSeededPolicies() {
        Set<RoleIdDomainValueObj> roleIds = Set.of(new RoleIdDomainValueObj(SEEDED_ROLE_ID));

        List<DataPermissionPolicyDomainAggregate> policies = dataPermissionPolicyRepository
                .findByRoleIdsAndResourceId(roleIds, new ResourceIdDomainValueObj(SEEDED_RESOURCE_ID));

        TestIo.input("roleId", SEEDED_ROLE_ID);
        TestIo.input("resourceId", SEEDED_RESOURCE_ID);
        TestIo.output("count", policies.size());
        TestIo.output("firstScopeType", policies.get(0).getScopeType().name());
        assertTrue(!policies.isEmpty());
        assertEquals(DataScopeTypeDomainEnum.ALL, policies.get(0).getScopeType());
    }

    @Test
    void saveAndDelete_shouldPopulateAuditColumns() {
        LocalDateTime now = LocalDateTime.now();
        AccessToken operator = new AccessToken("op-user-1", "session-1", "operator", now, now.plusHours(1));
        TokenContext.withToken(operator, () -> {
            DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                    new DataPermissionPolicyIdDomainValueObj("test-data-policy-2"),
                    new RoleIdDomainValueObj(SEEDED_ROLE_ID), new ResourceIdDomainValueObj(SEEDED_RESOURCE_ID),
                    DataScopeTypeDomainEnum.SELF, List.of());
            dataPermissionPolicyRepository.save(policy);

            DataPermissionPolicyDomainAggregate found = dataPermissionPolicyRepository
                    .findById(new DataPermissionPolicyIdDomainValueObj("test-data-policy-2")).orElseThrow();
            TestIo.input("policyId", "test-data-policy-2");
            TestIo.input("operator", "op-user-1");
            TestIo.output("createdBy", found.getCreatedBy());
            TestIo.output("updatedBy", found.getUpdatedBy());
            assertNotNull(found.getCreatedAt());
            assertNotNull(found.getUpdatedAt());
            assertEquals("op-user-1", found.getCreatedBy());
            assertEquals("op-user-1", found.getUpdatedBy());

            dataPermissionPolicyRepository.deleteById(new DataPermissionPolicyIdDomainValueObj("test-data-policy-2"));
            DataPermissionPolicyInfraDataObj deleted = dataPermissionPolicyMapper.selectById("test-data-policy-2");
            TestIo.output("deleted", deleted.getDeleted());
            TestIo.output("deletedBy", deleted.getDeletedBy());
            TestIo.output("deletedAt", deleted.getDeletedAt());
            assertEquals(Boolean.TRUE, deleted.getDeleted());
            assertEquals("op-user-1", deleted.getDeletedBy());
            assertNotNull(deleted.getDeletedAt());
            return null;
        });
    }

}
