package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.domains.auth.domain.model.aggregate.Permission;
import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.domain.model.aggregate.Role;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceType;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatus;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionResourceMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RoleMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RolePermissionMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleMapper;
import com.drizzlepal.commons.test.TestIo;

class AuthQueryRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    private static final String SEEDED_ADMIN_ID = "super.admin.user";

    private static final String SEEDED_PERMISSION_ID = "super.admin.permission";

    @Autowired
    private AuthQueryRepositoryImpl authQueryRepository;

    @Autowired
    private UserRepositoryImpl userRepository;

    @Autowired
    private RoleRepositoryImpl roleRepository;

    @Autowired
    private PermissionRepositoryImpl permissionRepository;

    @Autowired
    private ResourceRepositoryImpl resourceRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private RoleMapper roleMapper;

    @Autowired
    private RolePermissionMapper rolePermissionMapper;

    @Autowired
    private PermissionMapper permissionMapper;

    @Autowired
    private PermissionResourceMapper permissionResourceMapper;

    @Autowired
    private ResourceMapper resourceMapper;

    @BeforeEach
    void setUp() {
        userRoleMapper.deleteByUserId("rbac-user-1");
        rolePermissionMapper.deleteByRoleId("rbac-role-1");
        permissionResourceMapper.deleteByPermissionId("rbac-perm-1");
        userMapper.deleteById("rbac-user-1");
        roleMapper.deleteById("rbac-role-1");
        permissionMapper.deleteById("rbac-perm-1");
        resourceMapper.deleteById("rbac-res-1");
        resourceMapper.deleteById("rbac-res-2");
    }

    @Test
    void findPermissionIdsByUserId_shouldReturnPermissions() {
        resourceRepository.save(new Resource(new ResourceId("rbac-res-1"), ResourceType.API, "Test API"));
        permissionRepository.save(new Permission(new PermissionId("rbac-perm-1"), "Test Permission",
                Set.of(new ResourceId("rbac-res-1"))));
        roleRepository.save(new Role(new RoleId("rbac-role-1"), "Test Role", RoleStatus.ACTIVE,
                Set.of(new PermissionId("rbac-perm-1"))));
        userRepository
                .save(new User(new UserId("rbac-user-1"), "rbacuser1", Password.fromPlainText("pass", passwordEncoder),
                        "rbac@example.com", null, Set.of(new RoleId("rbac-role-1")), UserStatus.ACTIVE));

        Set<PermissionId> permissionIds = authQueryRepository.findPermissionIdsByUserId(new UserId("rbac-user-1"));

        TestIo.input("userId", "rbac-user-1");
        TestIo.output("permissionCount", permissionIds.size());
        TestIo.output("hasPerm1", permissionIds.contains(new PermissionId("rbac-perm-1")));
        assertEquals(1, permissionIds.size());
        assertTrue(permissionIds.contains(new PermissionId("rbac-perm-1")));
    }

    @Test
    void findResourceIdsByUserId_shouldReturnResources() {
        resourceRepository.save(new Resource(new ResourceId("rbac-res-1"), ResourceType.API, "API One"));
        resourceRepository.save(new Resource(new ResourceId("rbac-res-2"), ResourceType.API, "API Two"));
        permissionRepository.save(new Permission(new PermissionId("rbac-perm-1"), "Multi Resource Perm",
                Set.of(new ResourceId("rbac-res-1"), new ResourceId("rbac-res-2"))));
        roleRepository.save(new Role(new RoleId("rbac-role-1"), "Test Role", RoleStatus.ACTIVE,
                Set.of(new PermissionId("rbac-perm-1"))));
        userRepository
                .save(new User(new UserId("rbac-user-1"), "rbacuser2", Password.fromPlainText("pass", passwordEncoder),
                        "rbac2@example.com", null, Set.of(new RoleId("rbac-role-1")), UserStatus.ACTIVE));

        Set<ResourceId> resourceIds = authQueryRepository.findResourceIdsByUserId(new UserId("rbac-user-1"));

        TestIo.input("userId", "rbac-user-1");
        TestIo.output("resourceCount", resourceIds.size());
        TestIo.output("hasRes1", resourceIds.contains(new ResourceId("rbac-res-1")));
        TestIo.output("hasRes2", resourceIds.contains(new ResourceId("rbac-res-2")));
        assertEquals(2, resourceIds.size());
        assertTrue(resourceIds.contains(new ResourceId("rbac-res-1")));
        assertTrue(resourceIds.contains(new ResourceId("rbac-res-2")));
    }

    @Test
    void findPermissionIdsByUserId_shouldReturnEmptyForNoRole() {
        userRepository
                .save(new User(new UserId("rbac-user-1"), "rbacnorole", Password.fromPlainText("pass", passwordEncoder),
                        "norole@example.com", null, Set.of(), UserStatus.ACTIVE));

        Set<PermissionId> permissionIds = authQueryRepository.findPermissionIdsByUserId(new UserId("rbac-user-1"));

        TestIo.input("userId", "rbac-user-1");
        TestIo.output("isEmpty", permissionIds.isEmpty());
        assertTrue(permissionIds.isEmpty());
    }

    @Test
    void findResourceIdsByUserId_shouldReturnEmptyForNoPermission() {
        resourceRepository.save(new Resource(new ResourceId("rbac-res-1"), ResourceType.API, "Orphan API"));
        permissionRepository.save(new Permission(new PermissionId("rbac-perm-1"), "Empty Permission", Set.of()));
        roleRepository.save(new Role(new RoleId("rbac-role-1"), "Empty Role", RoleStatus.ACTIVE,
                Set.of(new PermissionId("rbac-perm-1"))));
        userRepository
                .save(new User(new UserId("rbac-user-1"), "rbacempty", Password.fromPlainText("pass", passwordEncoder),
                        "empty@example.com", null, Set.of(new RoleId("rbac-role-1")), UserStatus.ACTIVE));

        Set<ResourceId> resourceIds = authQueryRepository.findResourceIdsByUserId(new UserId("rbac-user-1"));

        TestIo.input("userId", "rbac-user-1");
        TestIo.output("isEmpty", resourceIds.isEmpty());
        assertTrue(resourceIds.isEmpty());
    }

    @Test
    void findPermissionIdsByUserId_shouldReturnSeededSuperAdminPermission() {
        Set<PermissionId> permissionIds = authQueryRepository.findPermissionIdsByUserId(new UserId(SEEDED_ADMIN_ID));

        TestIo.input("userId", SEEDED_ADMIN_ID);
        TestIo.output("permissionCount", permissionIds.size());
        TestIo.output("hasSeededPermission", permissionIds.contains(new PermissionId(SEEDED_PERMISSION_ID)));
        assertTrue(permissionIds.contains(new PermissionId(SEEDED_PERMISSION_ID)));
    }

    @Test
    void findResourceIdsByUserId_shouldReturnSeededAdminResources() {
        Set<ResourceId> resourceIds = authQueryRepository.findResourceIdsByUserId(new UserId(SEEDED_ADMIN_ID));

        TestIo.input("userId", SEEDED_ADMIN_ID);
        TestIo.output("resourceCount", resourceIds.size());
        TestIo.output("hasUsersPageResource", resourceIds.contains(new ResourceId("api.admin.users.page")));
        TestIo.output("hasUsersDetailResource", resourceIds.contains(new ResourceId("api.admin.users.detail")));
        TestIo.output("hasUsersCreateResource", resourceIds.contains(new ResourceId("api.admin.users.create")));
        TestIo.output("hasUsersUpdateResource", resourceIds.contains(new ResourceId("api.admin.users.update")));
        TestIo.output("hasUsersDeleteResource", resourceIds.contains(new ResourceId("api.admin.users.delete")));
        TestIo.output("hasRolesPageResource", resourceIds.contains(new ResourceId("api.admin.roles.page")));
        TestIo.output("hasOrganizationsTreeResource",
                resourceIds.contains(new ResourceId("api.admin.organizations.tree")));
        // 159 = seed 后 super.admin 持有的全部资源（含 agentic sessions、tool 域、audit 日志、
        // system-backups、前端菜单资源与内容检索重建 api.admin.content.reindex）
        assertEquals(159, resourceIds.size());
        assertTrue(resourceIds.contains(new ResourceId("api.admin.content.reindex")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.users.page")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.users.detail")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.users.create")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.users.update")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.users.delete")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.roles.page")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.roles.detail")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.roles.create")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.roles.update")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.roles.delete")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.roles.all")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.permissions.page")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.permissions.detail")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.permissions.create")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.permissions.update")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.permissions.delete")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.permissions.all")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.resources.page")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.resources.detail")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.resources.create")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.resources.update")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.resources.delete")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.resources.all")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.organizations.page")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.organizations.detail")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.organizations.create")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.organizations.update")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.organizations.delete")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.organizations.tree")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.data-permission-policies.create")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.data-permission-policies.delete")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.data-permission-policies.detail")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.data-permission-policies.page")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.data-permission-policies.update")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.system-settings.detail")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.system-settings.update")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tag-categories.create")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tag-categories.delete")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tag-categories.detail")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tag-categories.page")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tag-categories.tree")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tag-categories.update")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tags.all")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tags.create")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tags.delete")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tags.detail")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tags.page")));
        assertTrue(resourceIds.contains(new ResourceId("api.admin.tags.update")));
    }

}
