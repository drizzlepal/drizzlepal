package com.drizzlepal.domains.auth.infrastructure.persistence.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.query.DataPermissionPolicyQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.repository.DataPermissionPolicyRepositoryImpl;

class DataPermissionPolicyQueryImplIntegrationTest extends AbstractIntegrationTest {

    private static final String ROLE_ID = "super.admin";

    private static final String RESOURCE_ID = "api.admin.tags.page";

    @Autowired
    private DataPermissionPolicyQuery dataPermissionPolicyQuery;

    @Autowired
    private DataPermissionPolicyRepositoryImpl dataPermissionPolicyRepository;

    @Autowired
    private DataPermissionPolicyMapper dataPermissionPolicyMapper;

    @Autowired
    private com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyScopeValueMapper dataPermissionPolicyScopeValueMapper;

    @BeforeEach
    void setUp() {
        for (String id : List.of("query-policy-1", "query-policy-2", "query-policy-3")) {
            dataPermissionPolicyScopeValueMapper.delete(
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyScopeValueDO>()
                            .eq("policy_id", id));
            dataPermissionPolicyMapper.deleteById(id);
        }

        dataPermissionPolicyRepository.save(new DataPermissionPolicy(new DataPermissionPolicyId("query-policy-1"),
                new RoleId(ROLE_ID), new ResourceId(RESOURCE_ID), DataScopeType.SELF, List.of()));
        dataPermissionPolicyRepository
                .save(new DataPermissionPolicy(new DataPermissionPolicyId("query-policy-2"), new RoleId(ROLE_ID),
                        new ResourceId("api.admin.tags.detail"), DataScopeType.TAG_ID_WHITELIST, List.of("tag-1")));
        dataPermissionPolicyRepository
                .save(new DataPermissionPolicy(new DataPermissionPolicyId("query-policy-3"), new RoleId("role.other"),
                        new ResourceId(RESOURCE_ID), DataScopeType.TAG_ID_BLACKLIST, List.of("tag-2")));
    }

    @Test
    void findPage_shouldReturnPaginatedResults() {
        var page = dataPermissionPolicyQuery.findPage(1, 2, null, null);

        TestIo.input("page", 1);
        TestIo.input("size", 2);
        TestIo.output("total", page.getTotal());
        TestIo.output("recordCount", page.getRecords().size());
        assertTrue(page.getTotal() >= 3);
        assertEquals(2, page.getRecords().size());
    }

    @Test
    void findPage_shouldFilterByRoleId() {
        var page = dataPermissionPolicyQuery.findPage(1, 100, ROLE_ID, null);

        TestIo.input("roleId", ROLE_ID);
        TestIo.output("total", page.getTotal());
        assertTrue(page.getTotal() >= 2);
        assertTrue(page.getRecords().stream().anyMatch(record -> "query-policy-1".equals(record.getId().getValue())));
    }

    @Test
    void findPage_shouldFilterByResourceId() {
        var page = dataPermissionPolicyQuery.findPage(1, 100, null, RESOURCE_ID);

        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("total", page.getTotal());
        assertTrue(page.getTotal() >= 2);
        assertTrue(page.getRecords().stream().anyMatch(record -> "query-policy-1".equals(record.getId().getValue())));
    }

    @Test
    void findPage_shouldReturnEmptyWhenNoMatch() {
        var page = dataPermissionPolicyQuery.findPage(1, 10, "missing-role", null);

        TestIo.input("roleId", "missing-role");
        TestIo.output("total", page.getTotal());
        TestIo.output("isEmpty", page.getRecords().isEmpty());
        assertEquals(0, page.getTotal());
        assertTrue(page.getRecords().isEmpty());
    }
}
