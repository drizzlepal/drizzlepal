package com.drizzlepal.domains.auth.infrastructure.controller.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/**
 * Auth 基础设施响应/请求/数据对象 POJO 覆盖测试：实例化并调用全部构造函数、getter/setter，
 * 覆盖未覆盖的方法数。
 */
class AuthInfraPojoTest {

    @Test
    void authInfoInfraResult_allMethods() {
        AuthInfoInfraResult result = new AuthInfoInfraResult();
        result.setUserId("user-1");
        result.setUsername("alice");
        result.setSessionId("sess-1");
        result.setRoleIds(List.of("role-1"));
        result.setPermissionIds(List.of("perm-1"));
        result.setResourceIds(List.of("res-1"));

        TestIo.input("userId", result.getUserId());
        assertEquals("user-1", result.getUserId());
        assertEquals("alice", result.getUsername());
        assertEquals("sess-1", result.getSessionId());
        assertEquals(List.of("role-1"), result.getRoleIds());
        assertEquals(List.of("perm-1"), result.getPermissionIds());
        assertEquals(List.of("res-1"), result.getResourceIds());
        TestIo.output("allFields", true);

        AuthInfoInfraResult full = new AuthInfoInfraResult("u", "name", "s", List.of("r"), List.of("p"), List.of("res"));
        assertEquals("u", full.getUserId());
        TestIo.output("ctor", full.getUsername());
    }

    @Test
    void organizationTreeNodeInfraResult_allMethods() {
        OrganizationTreeNodeInfraResult result = new OrganizationTreeNodeInfraResult();
        result.setId("org-1");
        result.setName("org");
        result.setParentId("parent-1");
        result.setSort(1);
        result.setStatus("ACTIVE");
        result.setDescription("desc");
        result.setTagIds(List.of("tag-1"));
        result.setCreatedBy("admin");
        result.setUpdatedBy("admin");

        TestIo.input("id", result.getId());
        assertEquals("org-1", result.getId());
        assertEquals("org", result.getName());
        assertEquals("parent-1", result.getParentId());
        assertEquals(Integer.valueOf(1), result.getSort());
        assertEquals("ACTIVE", result.getStatus());
        assertEquals("desc", result.getDescription());
        assertEquals(List.of("tag-1"), result.getTagIds());
        assertEquals("admin", result.getCreatedBy());
        assertEquals("admin", result.getUpdatedBy());
        TestIo.output("allFields", true);

        OrganizationTreeNodeInfraResult full = new OrganizationTreeNodeInfraResult(
                "id", "name", "pid", 1, "status", "desc", List.of("t"), "cb", "ub",
                LocalDateTime.now(), LocalDateTime.now(), List.of());
        assertEquals("id", full.getId());
        TestIo.output("ctor", full.getName());
    }

    @Test
    void organizationInfraResult_allMethods() {
        OrganizationInfraResult result = new OrganizationInfraResult();
        result.setId("org-1");
        result.setName("org");
        result.setParentId("parent-1");
        result.setSort(1);
        result.setStatus("ACTIVE");
        result.setDescription("desc");
        result.setTagIds(List.of("tag-1"));
        result.setCreatedBy("admin");
        result.setUpdatedBy("admin");

        TestIo.input("id", result.getId());
        assertEquals("org-1", result.getId());
        assertEquals("org", result.getName());
        TestIo.output("allFields", true);

        OrganizationInfraResult full = new OrganizationInfraResult(
                "id", "name", "pid", 1, "status", "desc", List.of("t"), "cb", "ub",
                LocalDateTime.now(), LocalDateTime.now());
        assertEquals("id", full.getId());
        TestIo.output("ctor", full.getName());
    }

    @Test
    void userInfraResult_allMethods() {
        UserInfraResult result = new UserInfraResult();
        result.setId("user-1");
        result.setUsername("alice");
        result.setEmail("a@x.com");
        result.setMobile("13800000000");
        result.setStatus("ACTIVE");
        result.setRoleIds(Set.of("role-1"));
        result.setCreatedBy("admin");
        result.setUpdatedBy("admin");
        result.setCreatedAt(LocalDateTime.now());
        result.setUpdatedAt(LocalDateTime.now());

        TestIo.input("id", result.getId());
        assertEquals("user-1", result.getId());
        assertEquals("alice", result.getUsername());
        assertEquals("a@x.com", result.getEmail());
        assertEquals("13800000000", result.getMobile());
        assertEquals("ACTIVE", result.getStatus());
        assertEquals(Set.of("role-1"), result.getRoleIds());
        TestIo.output("allFields", true);

        UserInfraResult full = new UserInfraResult(
                "id", "name", "email", "mobile", "status", Set.of("r"), "cb", "ub",
                LocalDateTime.now(), LocalDateTime.now(), true);
        assertEquals("id", full.getId());
        TestIo.output("ctor", full.getUsername());
    }

    @Test
    void resourceInfraResult_allMethods() {
        ResourceInfraResult result = new ResourceInfraResult();
        result.setId("res-1");
        result.setType("api");
        result.setName("name");
        result.setCreatedBy("admin");
        result.setUpdatedBy("admin");
        result.setCreatedAt(LocalDateTime.now());
        result.setUpdatedAt(LocalDateTime.now());
        result.setBuiltIn(false);
        result.setTagId("tag-1");

        TestIo.input("id", result.getId());
        assertEquals("res-1", result.getId());
        assertEquals("api", result.getType());
        assertEquals("name", result.getName());
        assertEquals("admin", result.getCreatedBy());
        assertFalse(result.isBuiltIn());
        assertEquals("tag-1", result.getTagId());
        TestIo.output("allFields", true);

        ResourceInfraResult full = new ResourceInfraResult(
                "id", "type", "name", "cb", "ub", LocalDateTime.now(), LocalDateTime.now(), true, "tag");
        assertEquals("id", full.getId());
        TestIo.output("ctor", full.getType());
    }

    @Test
    void dataPermissionPolicyInfraResult_allMethods() {
        DataPermissionPolicyInfraResult result = new DataPermissionPolicyInfraResult();
        result.setId("p-1");
        result.setRoleId("role-1");
        result.setResourceId("res-1");
        result.setScopeType("TAG_ID_WHITELIST");
        result.setScopeValues(List.of("v1", "v2"));
        result.setCreatedBy("admin");
        result.setUpdatedBy("admin");
        result.setCreatedAt(LocalDateTime.now());
        result.setUpdatedAt(LocalDateTime.now());

        TestIo.input("id", result.getId());
        assertEquals("p-1", result.getId());
        assertEquals("role-1", result.getRoleId());
        assertEquals("res-1", result.getResourceId());
        assertEquals("TAG_ID_WHITELIST", result.getScopeType());
        assertEquals(List.of("v1", "v2"), result.getScopeValues());
        TestIo.output("allFields", true);

        DataPermissionPolicyInfraResult full = new DataPermissionPolicyInfraResult(
                "id", "role", "res", "type", List.of("v"), "cb", "ub", LocalDateTime.now(), LocalDateTime.now());
        assertEquals("id", full.getId());
        TestIo.output("ctor", full.getRoleId());
    }

    @Test
    void roleInfraResult_allMethods() {
        RoleInfraResult result = new RoleInfraResult();
        result.setId("role-1");
        result.setName("role");
        result.setStatus("ACTIVE");
        result.setPermissionIds(Set.of("perm-1"));
        result.setCreatedBy("admin");
        result.setUpdatedBy("admin");
        result.setCreatedAt(LocalDateTime.now());
        result.setUpdatedAt(LocalDateTime.now());
        result.setBuiltIn(false);

        TestIo.input("id", result.getId());
        assertEquals("role-1", result.getId());
        assertEquals("role", result.getName());
        assertEquals("ACTIVE", result.getStatus());
        assertEquals(Set.of("perm-1"), result.getPermissionIds());
        assertFalse(result.isBuiltIn());
        TestIo.output("allFields", true);

        RoleInfraResult full = new RoleInfraResult(
                "id", "name", "status", Set.of("p"), "cb", "ub", LocalDateTime.now(), LocalDateTime.now(), true);
        assertEquals("id", full.getId());
        TestIo.output("ctor", full.getName());
    }

    @Test
    void permissionInfraResult_allMethods() {
        PermissionInfraResult result = new PermissionInfraResult();
        result.setId("perm-1");
        result.setName("perm");
        result.setResourceIds(Set.of("res-1"));
        result.setCreatedBy("admin");
        result.setUpdatedBy("admin");
        result.setCreatedAt(LocalDateTime.now());
        result.setUpdatedAt(LocalDateTime.now());
        result.setBuiltIn(false);

        TestIo.input("id", result.getId());
        assertEquals("perm-1", result.getId());
        assertEquals("perm", result.getName());
        assertEquals(Set.of("res-1"), result.getResourceIds());
        assertFalse(result.isBuiltIn());
        TestIo.output("allFields", true);

        PermissionInfraResult full = new PermissionInfraResult(
                "id", "name", Set.of("r"), "cb", "ub", LocalDateTime.now(), LocalDateTime.now(), true);
        assertEquals("id", full.getId());
        TestIo.output("ctor", full.getName());
    }

    @Test
    void authTokenInfraResult_allMethods() {
        AuthTokenInfraResult result = new AuthTokenInfraResult();
        result.setUserId("user-1");
        result.setSessionId("sess-1");
        result.setAccessToken("token");
        result.setAccessTokenExpiresAt(LocalDateTime.now());
        result.setRefreshToken("rtoken");
        result.setRefreshTokenExpiresAt(LocalDateTime.now());

        TestIo.input("userId", result.getUserId());
        assertEquals("user-1", result.getUserId());
        assertEquals("sess-1", result.getSessionId());
        assertEquals("token", result.getAccessToken());
        assertNotNull(result.getAccessTokenExpiresAt());
        assertEquals("rtoken", result.getRefreshToken());
        assertNotNull(result.getRefreshTokenExpiresAt());
        TestIo.output("allFields", true);

        AuthTokenInfraResult full = new AuthTokenInfraResult(
                "u", "s", "t", LocalDateTime.now(), "rt", LocalDateTime.now());
        assertEquals("u", full.getUserId());
        TestIo.output("ctor", full.getSessionId());
    }

    @Test
    void settingValueResponse_allMethods() {
        SettingValueResponse response = new SettingValueResponse(
                "key", "scopeType", "scopeId", "valueJson", "createdBy", "updatedBy",
                LocalDateTime.now(), LocalDateTime.now());

        TestIo.input("key", response.getKey());
        assertEquals("key", response.getKey());
        assertEquals("scopeType", response.getScopeType());
        assertEquals("scopeId", response.getScopeId());
        assertEquals("valueJson", response.getValueJson());
        assertEquals("createdBy", response.getCreatedBy());
        assertEquals("updatedBy", response.getUpdatedBy());
        assertNotNull(response.getCreatedAt());
        assertNotNull(response.getUpdatedAt());
        TestIo.output("allFields", true);
    }
}
