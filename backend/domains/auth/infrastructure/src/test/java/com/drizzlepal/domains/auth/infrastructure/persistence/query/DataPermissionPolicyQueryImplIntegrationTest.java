package com.drizzlepal.domains.auth.infrastructure.persistence.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicyDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyInfraMapper;

class DataPermissionPolicyQueryImplIntegrationTest extends AbstractIntegrationTest {

    private static final String ROLE_ID = "super.admin";

    private static final String RESOURCE_ID = "api.admin.tags.page";

    @Autowired
    private DataPermissionPolicyRepositoryDomainRepository dataPermissionPolicyRepository;

    @Autowired
    private DataPermissionPolicyInfraMapper dataPermissionPolicyMapper;

    @Autowired
    private com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyScopeValueInfraMapper dataPermissionPolicyScopeValueMapper;

    @BeforeEach
    void setUp() {
        for (String id : List.of("query-policy-1", "query-policy-2", "query-policy-3")) {
            dataPermissionPolicyScopeValueMapper.delete(
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyScopeValueInfraDataObj>()
                            .eq("policy_id", id));
            dataPermissionPolicyMapper.deleteById(id);
        }

        dataPermissionPolicyRepository.save(new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("query-policy-1"), new RoleIdDomainValueObj(ROLE_ID),
                new ResourceIdDomainValueObj(RESOURCE_ID), DataScopeTypeDomainEnum.SELF, List.of()));
        dataPermissionPolicyRepository.save(
                new DataPermissionPolicyDomainAggregate(new DataPermissionPolicyIdDomainValueObj("query-policy-2"),
                        new RoleIdDomainValueObj(ROLE_ID), new ResourceIdDomainValueObj("api.admin.tags.detail"),
                        DataScopeTypeDomainEnum.TAG_ID_WHITELIST, List.of("tag-1")));
        dataPermissionPolicyRepository.save(new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("query-policy-3"), new RoleIdDomainValueObj("role.other"),
                new ResourceIdDomainValueObj(RESOURCE_ID), DataScopeTypeDomainEnum.TAG_ID_BLACKLIST, List.of("tag-2")));
    }

    @Test
    void findPage_shouldReturnPaginatedResults() {
        var page = dataPermissionPolicyRepository.findPage(1, 2, null, null);

        TestIo.input("page", 1);
        TestIo.input("size", 2);
        TestIo.output("total", page.getTotal());
        TestIo.output("recordCount", page.getRecords().size());
        assertTrue(page.getTotal() >= 3);
        assertEquals(2, page.getRecords().size());
    }

    @Test
    void findPage_shouldFilterByRoleId() {
        var page = dataPermissionPolicyRepository.findPage(1, 100, ROLE_ID, null);

        TestIo.input("roleId", ROLE_ID);
        TestIo.output("total", page.getTotal());
        assertTrue(page.getTotal() >= 2);
        assertTrue(page.getRecords().stream().anyMatch(record -> "query-policy-1".equals(record.getId().getValue())));
    }

    @Test
    void findPage_shouldFilterByResourceId() {
        var page = dataPermissionPolicyRepository.findPage(1, 100, null, RESOURCE_ID);

        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("total", page.getTotal());
        assertTrue(page.getTotal() >= 2);
        assertTrue(page.getRecords().stream().anyMatch(record -> "query-policy-1".equals(record.getId().getValue())));
    }

    @Test
    void findPage_shouldReturnEmptyWhenNoMatch() {
        var page = dataPermissionPolicyRepository.findPage(1, 10, "missing-role", null);

        TestIo.input("roleId", "missing-role");
        TestIo.output("total", page.getTotal());
        TestIo.output("isEmpty", page.getRecords().isEmpty());
        assertEquals(0, page.getTotal());
        assertTrue(page.getRecords().isEmpty());
    }
}
