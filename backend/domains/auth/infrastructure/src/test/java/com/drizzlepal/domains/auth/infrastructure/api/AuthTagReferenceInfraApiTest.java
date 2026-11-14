package com.drizzlepal.domains.auth.infrastructure.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.api.result.AuthTagReferenceCountRpcApiResult;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationTagInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingTagInfraMapper;

/**
 * {@link AuthTagReferenceInfraApi} 单元测试（Mockito，不依赖数据库）：标签引用统计与重映射。
 */
class AuthTagReferenceInfraApiTest {

    private static final String TAG_ID = "tag-1";
    private static final String FROM_TAG_ID = "from-tag";
    private static final String TO_TAG_ID = "to-tag";

    private ResourceInfraMapper resourceMapper;
    private OrganizationTagInfraMapper organizationTagMapper;
    private SettingTagInfraMapper settingTagMapper;
    private DataPermissionPolicyInfraMapper dataPermissionPolicyMapper;
    private AuthTagReferenceInfraApi api;

    @BeforeEach
    void setUp() {
        resourceMapper = mock(ResourceInfraMapper.class);
        organizationTagMapper = mock(OrganizationTagInfraMapper.class);
        settingTagMapper = mock(SettingTagInfraMapper.class);
        dataPermissionPolicyMapper = mock(DataPermissionPolicyInfraMapper.class);
        api = new AuthTagReferenceInfraApi(resourceMapper, organizationTagMapper, settingTagMapper,
                dataPermissionPolicyMapper);
    }

    @Test
    void countTagReferences_returnsAggregatedResult() {
        when(resourceMapper.countByTagId(TAG_ID)).thenReturn(5L);
        when(organizationTagMapper.countByTagId(TAG_ID)).thenReturn(3L);
        when(settingTagMapper.countByTagId(TAG_ID)).thenReturn(2L);
        when(dataPermissionPolicyMapper.countByTagIdInScopeValues(TAG_ID)).thenReturn(1L);

        TestIo.input("tagId", TAG_ID);
        AuthTagReferenceCountRpcApiResult result = api.countTagReferences(TAG_ID);

        TestIo.output("resourceReferences", result.getResourceReferences());
        TestIo.output("organizationReferences", result.getOrganizationReferences());
        TestIo.output("dataPolicyReferences", result.getDataPolicyReferences());
        TestIo.output("total", result.getTotal());

        assertNotNull(result);
        assertEquals(5L, result.getResourceReferences());
        assertEquals(5L, result.getOrganizationReferences()); // 3 + 2
        assertEquals(1L, result.getDataPolicyReferences());
        assertEquals(11L, result.getTotal());
    }

    @Test
    void remapTagReferences_returnsSumOfRemappedCounts() {
        when(resourceMapper.remapTagId(FROM_TAG_ID, TO_TAG_ID)).thenReturn(10);
        when(organizationTagMapper.remapTagId(FROM_TAG_ID, TO_TAG_ID)).thenReturn(20);
        when(settingTagMapper.remapTagId(FROM_TAG_ID, TO_TAG_ID)).thenReturn(30);
        when(dataPermissionPolicyMapper.updateScopeValue(FROM_TAG_ID, TO_TAG_ID)).thenReturn(40);

        TestIo.input("fromTagId", FROM_TAG_ID);
        TestIo.input("toTagId", TO_TAG_ID);
        long result = api.remapTagReferences(FROM_TAG_ID, TO_TAG_ID);

        TestIo.output("remapped", result);
        assertEquals(100, result);
    }
}
