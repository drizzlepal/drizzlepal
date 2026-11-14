package com.drizzlepal.domains.auth.infrastructure.controller.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingTagRelationInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserOrganizationRelationInfraDataObj;

/**
 * Auth 基础设施请求/数据对象 POJO 覆盖测试。
 */
class AuthInfraRequestPojoTest {

    @Test
    void organizationUpdateInfraRequest_allMethods() {
        OrganizationUpdateInfraRequest req = new OrganizationUpdateInfraRequest();
        req.setName("name");
        req.setParentId("parent-1");
        req.setSort(1);
        req.setDescription("desc");
        req.setTagIds(List.of("tag-1"));

        TestIo.input("name", req.getName());
        assertEquals("name", req.getName());
        assertEquals("parent-1", req.getParentId());
        assertEquals(Integer.valueOf(1), req.getSort());
        assertEquals("desc", req.getDescription());
        assertEquals(List.of("tag-1"), req.getTagIds());
        TestIo.output("allFields", true);
    }

    @Test
    void resourceCreateInfraRequest_allMethods() {
        ResourceCreateInfraRequest req = new ResourceCreateInfraRequest();
        req.setId("res-1");
        req.setType("api");
        req.setName("name");
        req.setTagId("tag-1");

        TestIo.input("id", req.getId());
        assertEquals("res-1", req.getId());
        assertEquals("api", req.getType());
        assertEquals("name", req.getName());
        assertEquals("tag-1", req.getTagId());
        TestIo.output("allFields", true);
    }

    @Test
    void resourceUpdateInfraRequest_allMethods() {
        ResourceUpdateInfraRequest req = new ResourceUpdateInfraRequest();
        req.setType("api");
        req.setName("name");
        req.setTagId("tag-1");

        TestIo.input("type", req.getType());
        assertEquals("api", req.getType());
        assertEquals("name", req.getName());
        assertEquals("tag-1", req.getTagId());
        TestIo.output("allFields", true);
    }

    @Test
    void roleUpdateInfraRequest_allMethods() {
        RoleUpdateInfraRequest req = new RoleUpdateInfraRequest();
        req.setName("role");
        req.setPermissionIds(Set.of("perm-1"));

        TestIo.input("name", req.getName());
        assertEquals("role", req.getName());
        assertEquals(Set.of("perm-1"), req.getPermissionIds());
        TestIo.output("allFields", true);
    }

    @Test
    void permissionUpdateInfraRequest_allMethods() {
        PermissionUpdateInfraRequest req = new PermissionUpdateInfraRequest();
        req.setName("perm");
        req.setResourceIds(Set.of("res-1"));

        TestIo.input("name", req.getName());
        assertEquals("perm", req.getName());
        assertEquals(Set.of("res-1"), req.getResourceIds());
        TestIo.output("allFields", true);
    }

    @Test
    void dataPermissionPolicyImportInfraRequest_allMethods() {
        DataPermissionPolicyImportInfraRequest req = new DataPermissionPolicyImportInfraRequest();
        req.setPolicies(List.of());

        TestIo.input("policies", req.getPolicies());
        assertNotNull(req.getPolicies());
        assertTrue(req.getPolicies().isEmpty());
        TestIo.output("allFields", true);
    }

    @Test
    void userOrganizationRelationInfraDataObj_allMethods() {
        UserOrganizationRelationInfraDataObj obj = new UserOrganizationRelationInfraDataObj();
        obj.setId(1L);
        obj.setUserId("user-1");
        obj.setOrganizationId("org-1");
        obj.setIsPrimary(true);
        obj.setCreatedAt(LocalDateTime.now());

        TestIo.input("id", obj.getId());
        assertEquals(Long.valueOf(1L), obj.getId());
        assertEquals("user-1", obj.getUserId());
        assertEquals("org-1", obj.getOrganizationId());
        assertTrue(obj.getIsPrimary());
        assertNotNull(obj.getCreatedAt());
        TestIo.output("allFields", true);
    }

    @Test
    void settingTagRelationInfraDataObj_allMethods() {
        SettingTagRelationInfraDataObj obj = new SettingTagRelationInfraDataObj();
        obj.setSettingId("setting-1");
        obj.setTagId("tag-1");

        TestIo.input("settingId", obj.getSettingId());
        assertEquals("setting-1", obj.getSettingId());
        assertEquals("tag-1", obj.getTagId());
        TestIo.output("allFields", true);
    }
}
