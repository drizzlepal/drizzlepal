package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.domains.auth.domain.model.aggregate.PermissionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.ResourceDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.RoleDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionResourceInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RoleInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RolePermissionInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleInfraMapper;
import com.drizzlepal.commons.test.TestIo;

class AuthQueryRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    private static final String SEEDED_ADMIN_ID = "super.admin.user";

    private static final String SEEDED_PERMISSION_ID = "super.admin.permission";

    @Autowired
    private AuthQueryInfraRepository authQueryRepository;

    @Autowired
    private UserInfraRepository userRepository;

    @Autowired
    private RoleInfraRepository roleRepository;

    @Autowired
    private PermissionInfraRepository permissionRepository;

    @Autowired
    private ResourceInfraRepository resourceRepository;

    @Autowired
    private PasswordEncoderDomainPort passwordEncoder;

    @Autowired
    private UserInfraMapper userMapper;

    @Autowired
    private UserRoleInfraMapper userRoleMapper;

    @Autowired
    private RoleInfraMapper roleMapper;

    @Autowired
    private RolePermissionInfraMapper rolePermissionMapper;

    @Autowired
    private PermissionInfraMapper permissionMapper;

    @Autowired
    private PermissionResourceInfraMapper permissionResourceMapper;

    @Autowired
    private ResourceInfraMapper resourceMapper;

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
        resourceRepository.save(new ResourceDomainAggregate(new ResourceIdDomainValueObj("rbac-res-1"),
                ResourceTypeDomainEnum.API, "Test API"));
        permissionRepository.save(new PermissionDomainAggregate(new PermissionIdDomainValueObj("rbac-perm-1"),
                "Test PermissionDomainAggregate", Set.of(new ResourceIdDomainValueObj("rbac-res-1"))));
        roleRepository.save(new RoleDomainAggregate(new RoleIdDomainValueObj("rbac-role-1"), "Test RoleDomainAggregate",
                RoleStatusDomainEnum.ACTIVE, Set.of(new PermissionIdDomainValueObj("rbac-perm-1"))));
        userRepository.save(new UserDomainAggregate(new UserIdDomainValueObj("rbac-user-1"), "rbacuser1",
                PasswordDomainValueObj.fromPlainText("pass", passwordEncoder), "rbac@example.com", null,
                Set.of(new RoleIdDomainValueObj("rbac-role-1")), UserStatusDomainEnum.ACTIVE));

        Set<PermissionIdDomainValueObj> permissionIds = authQueryRepository
                .findPermissionIdsByUserId(new UserIdDomainValueObj("rbac-user-1"));

        TestIo.input("userId", "rbac-user-1");
        TestIo.output("permissionCount", permissionIds.size());
        TestIo.output("hasPerm1", permissionIds.contains(new PermissionIdDomainValueObj("rbac-perm-1")));
        assertEquals(1, permissionIds.size());
        assertTrue(permissionIds.contains(new PermissionIdDomainValueObj("rbac-perm-1")));
    }

    @Test
    void findResourceIdsByUserId_shouldReturnResources() {
        resourceRepository.save(new ResourceDomainAggregate(new ResourceIdDomainValueObj("rbac-res-1"),
                ResourceTypeDomainEnum.API, "API One"));
        resourceRepository.save(new ResourceDomainAggregate(new ResourceIdDomainValueObj("rbac-res-2"),
                ResourceTypeDomainEnum.API, "API Two"));
        permissionRepository.save(new PermissionDomainAggregate(new PermissionIdDomainValueObj("rbac-perm-1"),
                "Multi ResourceDomainAggregate Perm",
                Set.of(new ResourceIdDomainValueObj("rbac-res-1"), new ResourceIdDomainValueObj("rbac-res-2"))));
        roleRepository.save(new RoleDomainAggregate(new RoleIdDomainValueObj("rbac-role-1"), "Test RoleDomainAggregate",
                RoleStatusDomainEnum.ACTIVE, Set.of(new PermissionIdDomainValueObj("rbac-perm-1"))));
        userRepository.save(new UserDomainAggregate(new UserIdDomainValueObj("rbac-user-1"), "rbacuser2",
                PasswordDomainValueObj.fromPlainText("pass", passwordEncoder), "rbac2@example.com", null,
                Set.of(new RoleIdDomainValueObj("rbac-role-1")), UserStatusDomainEnum.ACTIVE));

        Set<ResourceIdDomainValueObj> resourceIds = authQueryRepository
                .findResourceIdsByUserId(new UserIdDomainValueObj("rbac-user-1"));

        TestIo.input("userId", "rbac-user-1");
        TestIo.output("resourceCount", resourceIds.size());
        TestIo.output("hasRes1", resourceIds.contains(new ResourceIdDomainValueObj("rbac-res-1")));
        TestIo.output("hasRes2", resourceIds.contains(new ResourceIdDomainValueObj("rbac-res-2")));
        assertEquals(2, resourceIds.size());
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("rbac-res-1")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("rbac-res-2")));
    }

    @Test
    void findPermissionIdsByUserId_shouldReturnEmptyForNoRole() {
        userRepository.save(new UserDomainAggregate(new UserIdDomainValueObj("rbac-user-1"), "rbacnorole",
                PasswordDomainValueObj.fromPlainText("pass", passwordEncoder), "norole@example.com", null, Set.of(),
                UserStatusDomainEnum.ACTIVE));

        Set<PermissionIdDomainValueObj> permissionIds = authQueryRepository
                .findPermissionIdsByUserId(new UserIdDomainValueObj("rbac-user-1"));

        TestIo.input("userId", "rbac-user-1");
        TestIo.output("isEmpty", permissionIds.isEmpty());
        assertTrue(permissionIds.isEmpty());
    }

    @Test
    void findResourceIdsByUserId_shouldReturnEmptyForNoPermission() {
        resourceRepository.save(new ResourceDomainAggregate(new ResourceIdDomainValueObj("rbac-res-1"),
                ResourceTypeDomainEnum.API, "Orphan API"));
        permissionRepository.save(new PermissionDomainAggregate(new PermissionIdDomainValueObj("rbac-perm-1"),
                "Empty PermissionDomainAggregate", Set.of()));
        roleRepository
                .save(new RoleDomainAggregate(new RoleIdDomainValueObj("rbac-role-1"), "Empty RoleDomainAggregate",
                        RoleStatusDomainEnum.ACTIVE, Set.of(new PermissionIdDomainValueObj("rbac-perm-1"))));
        userRepository.save(new UserDomainAggregate(new UserIdDomainValueObj("rbac-user-1"), "rbacempty",
                PasswordDomainValueObj.fromPlainText("pass", passwordEncoder), "empty@example.com", null,
                Set.of(new RoleIdDomainValueObj("rbac-role-1")), UserStatusDomainEnum.ACTIVE));

        Set<ResourceIdDomainValueObj> resourceIds = authQueryRepository
                .findResourceIdsByUserId(new UserIdDomainValueObj("rbac-user-1"));

        TestIo.input("userId", "rbac-user-1");
        TestIo.output("isEmpty", resourceIds.isEmpty());
        assertTrue(resourceIds.isEmpty());
    }

    @Test
    void findPermissionIdsByUserId_shouldReturnSeededSuperAdminPermission() {
        Set<PermissionIdDomainValueObj> permissionIds = authQueryRepository
                .findPermissionIdsByUserId(new UserIdDomainValueObj(SEEDED_ADMIN_ID));

        TestIo.input("userId", SEEDED_ADMIN_ID);
        TestIo.output("permissionCount", permissionIds.size());
        TestIo.output("hasSeededPermission",
                permissionIds.contains(new PermissionIdDomainValueObj(SEEDED_PERMISSION_ID)));
        assertTrue(permissionIds.contains(new PermissionIdDomainValueObj(SEEDED_PERMISSION_ID)));
    }

    @Test
    void findResourceIdsByUserId_shouldReturnSeededAdminResources() {
        Set<ResourceIdDomainValueObj> resourceIds = authQueryRepository
                .findResourceIdsByUserId(new UserIdDomainValueObj(SEEDED_ADMIN_ID));

        TestIo.input("userId", SEEDED_ADMIN_ID);
        TestIo.output("resourceCount", resourceIds.size());
        TestIo.output("hasUsersPageResource",
                resourceIds.contains(new ResourceIdDomainValueObj("api.admin.users.page")));
        TestIo.output("hasUsersDetailResource",
                resourceIds.contains(new ResourceIdDomainValueObj("api.admin.users.detail")));
        TestIo.output("hasUsersCreateResource",
                resourceIds.contains(new ResourceIdDomainValueObj("api.admin.users.create")));
        TestIo.output("hasUsersUpdateResource",
                resourceIds.contains(new ResourceIdDomainValueObj("api.admin.users.update")));
        TestIo.output("hasUsersDeleteResource",
                resourceIds.contains(new ResourceIdDomainValueObj("api.admin.users.delete")));
        TestIo.output("hasRolesPageResource",
                resourceIds.contains(new ResourceIdDomainValueObj("api.admin.roles.page")));
        TestIo.output("hasOrganizationsTreeResource",
                resourceIds.contains(new ResourceIdDomainValueObj("api.admin.organizations.tree")));
        // 214 = seed 后 super.admin 持有的全部资源（含 agentic sessions、tool 域、audit 日志、
        // system-backups、前端菜单资源与内容检索重建 api.admin.content.reindex：
        // 注解化重构后基线为 182，auth-0012 补种 41 个 @RequirePermission 注解资源后为 214）
        assertEquals(214, resourceIds.size());
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.content.reindex")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.users.page")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.users.detail")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.users.create")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.users.update")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.users.delete")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.roles.page")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.roles.detail")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.roles.create")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.roles.update")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.roles.delete")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.roles.all")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.permissions.page")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.permissions.detail")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.permissions.create")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.permissions.update")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.permissions.delete")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.permissions.all")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.resources.page")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.resources.detail")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.resources.create")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.resources.update")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.resources.delete")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.resources.all")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.organizations.page")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.organizations.detail")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.organizations.create")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.organizations.update")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.organizations.delete")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.organizations.tree")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.data-permission-policies.create")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.data-permission-policies.delete")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.data-permission-policies.detail")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.data-permission-policies.page")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.data-permission-policies.update")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.system-settings.detail")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.system-settings.update")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tag-categories.create")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tag-categories.delete")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tag-categories.detail")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tag-categories.page")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tag-categories.tree")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tag-categories.update")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tags.all")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tags.create")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tags.delete")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tags.detail")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tags.page")));
        assertTrue(resourceIds.contains(new ResourceIdDomainValueObj("api.admin.tags.update")));
    }

}
