package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** 简历基础设施数据对象单测：覆盖各 DataObj 的 getter/setter 与 Boolean 包装字段。 */
class AuthInfrastructureDataObjTest {

    @Test
    void userOrganizationRelationInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        UserOrganizationRelationInfraDataObj obj = new UserOrganizationRelationInfraDataObj();
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);
        obj.setId(1L);
        obj.setUserId("user-1");
        obj.setOrganizationId("org-1");
        obj.setIsPrimary(Boolean.TRUE);
        obj.setCreatedAt(now);

        TestIo.input("id", String.valueOf(obj.getId()));
        TestIo.input("userId", obj.getUserId());
        TestIo.input("isPrimary", obj.getIsPrimary());

        assertEquals(1L, obj.getId());
        assertEquals("user-1", obj.getUserId());
        assertEquals("org-1", obj.getOrganizationId());
        assertEquals(Boolean.TRUE, obj.getIsPrimary());
        assertEquals(now, obj.getCreatedAt());
    }

    @Test
    void userOrganizationRelationInfraDataObj_defaults_shouldBeNull() {
        UserOrganizationRelationInfraDataObj obj = new UserOrganizationRelationInfraDataObj();

        TestIo.input("id", String.valueOf(obj.getId()));

        assertNull(obj.getId());
        assertNull(obj.getUserId());
        assertNull(obj.getOrganizationId());
        assertNull(obj.getIsPrimary());
        assertNull(obj.getCreatedAt());
    }

    @Test
    void settingTagRelationInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        SettingTagRelationInfraDataObj obj = new SettingTagRelationInfraDataObj();
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);
        obj.setId("rel-1");
        obj.setSettingId("setting-1");
        obj.setTagId("tag-1");
        obj.setCreatedAt(now);

        TestIo.input("id", String.valueOf(obj.getId()));
        TestIo.input("settingId", obj.getSettingId());
        TestIo.input("tagId", obj.getTagId());

        assertEquals("rel-1", obj.getId());
        assertEquals("setting-1", obj.getSettingId());
        assertEquals("tag-1", obj.getTagId());
        assertEquals(now, obj.getCreatedAt());
    }

    @Test
    void settingTagRelationInfraDataObj_defaults_shouldBeNull() {
        SettingTagRelationInfraDataObj obj = new SettingTagRelationInfraDataObj();

        TestIo.input("id", String.valueOf(obj.getId()));

        assertNull(obj.getId());
        assertNull(obj.getSettingId());
        assertNull(obj.getTagId());
        assertNull(obj.getCreatedAt());
    }

    @Test
    void organizationTagRelationInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        OrganizationTagRelationInfraDataObj obj = new OrganizationTagRelationInfraDataObj();
        obj.setId("1");
        obj.setOrganizationId("org-1");
        obj.setTagId("tag-1");

        TestIo.input("id", "1");
        TestIo.input("organizationId", obj.getOrganizationId());
        TestIo.input("tagId", obj.getTagId());

        assertEquals("1", obj.getId());
        assertEquals("org-1", obj.getOrganizationId());
        assertEquals("tag-1", obj.getTagId());
    }

    @Test
    void organizationTagRelationInfraDataObj_defaults_shouldBeNull() {
        OrganizationTagRelationInfraDataObj obj = new OrganizationTagRelationInfraDataObj();

        TestIo.input("id", String.valueOf(obj.getId()));

        assertNull(obj.getId());
        assertNull(obj.getOrganizationId());
        assertNull(obj.getTagId());
    }

    @Test
    void permissionResourceRelationInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        PermissionResourceRelationInfraDataObj obj = new PermissionResourceRelationInfraDataObj();
        obj.setId("1");
        obj.setPermissionId("perm-1");
        obj.setResourceId("res-1");

        TestIo.input("id", "1");
        TestIo.input("permissionId", obj.getPermissionId());
        TestIo.input("resourceId", obj.getResourceId());

        assertEquals("1", obj.getId());
        assertEquals("perm-1", obj.getPermissionId());
        assertEquals("res-1", obj.getResourceId());
    }

    @Test
    void permissionResourceRelationInfraDataObj_defaults_shouldBeNull() {
        PermissionResourceRelationInfraDataObj obj = new PermissionResourceRelationInfraDataObj();

        TestIo.input("id", String.valueOf(obj.getId()));

        assertNull(obj.getId());
        assertNull(obj.getPermissionId());
        assertNull(obj.getResourceId());
    }

    @Test
    void rolePermissionRelationInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        RolePermissionRelationInfraDataObj obj = new RolePermissionRelationInfraDataObj();
        obj.setId("1");
        obj.setRoleId("role-1");
        obj.setPermissionId("perm-1");

        TestIo.input("id", "1");
        TestIo.input("roleId", obj.getRoleId());
        TestIo.input("permissionId", obj.getPermissionId());

        assertEquals("1", obj.getId());
        assertEquals("role-1", obj.getRoleId());
        assertEquals("perm-1", obj.getPermissionId());
    }

    @Test
    void rolePermissionRelationInfraDataObj_defaults_shouldBeNull() {
        RolePermissionRelationInfraDataObj obj = new RolePermissionRelationInfraDataObj();

        TestIo.input("id", String.valueOf(obj.getId()));

        assertNull(obj.getId());
        assertNull(obj.getRoleId());
        assertNull(obj.getPermissionId());
    }

    @Test
    void userRoleRelationInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        UserRoleRelationInfraDataObj obj = new UserRoleRelationInfraDataObj();
        obj.setId("1");
        obj.setUserId("user-1");
        obj.setRoleId("role-1");

        TestIo.input("id", "1");
        TestIo.input("userId", obj.getUserId());
        TestIo.input("roleId", obj.getRoleId());

        assertEquals("1", obj.getId());
        assertEquals("user-1", obj.getUserId());
        assertEquals("role-1", obj.getRoleId());
    }

    @Test
    void userRoleRelationInfraDataObj_defaults_shouldBeNull() {
        UserRoleRelationInfraDataObj obj = new UserRoleRelationInfraDataObj();

        TestIo.input("id", String.valueOf(obj.getId()));

        assertNull(obj.getId());
        assertNull(obj.getUserId());
        assertNull(obj.getRoleId());
    }

}
