package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenContext;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleInfraMapper;
import com.drizzlepal.commons.test.TestIo;

class UserRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    private static final String SEEDED_ADMIN_ID = "super.admin.user";

    private static final String SEEDED_ADMIN_USERNAME = "admin";

    private static final String SEEDED_ADMIN_PASSWORD = "Admin@123456";

    @Autowired
    private UserInfraRepository userRepository;

    @Autowired
    private UserInfraMapper userMapper;

    @Autowired
    private UserRoleInfraMapper userRoleMapper;

    @Autowired
    private PasswordEncoderDomainPort passwordEncoder;

    @BeforeEach
    void setUp() {
        userRoleMapper.deleteByUserId("test-user-1");
        userRoleMapper.deleteByUserId("test-user-2");
        userRoleMapper.deleteByUserId("test-findbyusername");
        userRoleMapper.deleteByUserId("test-findbyid");
        userRoleMapper.deleteByUserId("test-existsuser");
        userRoleMapper.deleteByUserId("test-deletable");
        userRoleMapper.deleteByUserId("test-audit");
        userMapper.deleteById("test-user-1");
        userMapper.deleteById("test-user-2");
        userMapper.deleteById("test-findbyusername");
        userMapper.deleteById("test-findbyid");
        userMapper.deleteById("test-existsuser");
        userMapper.deleteById("test-deletable");
        userMapper.deleteById("test-audit");
    }

    @Test
    void saveAndFindById() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("test-user-1");
        UserDomainAggregate user = new UserDomainAggregate(userId, "testuser1",
                PasswordDomainValueObj.fromPlainText("password", passwordEncoder), "test1@example.com", "13800138001",
                Set.of(new RoleIdDomainValueObj("role-1")), UserStatusDomainEnum.ACTIVE);
        userRepository.save(user);

        UserDomainAggregate found = userRepository.findById(userId).orElseThrow();
        TestIo.input("userId", "test-user-1");
        TestIo.output("username", found.getUsername());
        TestIo.output("email", found.getEmail());
        TestIo.output("passwordVerified", found.verifyPassword("password", passwordEncoder));
        assertEquals("testuser1", found.getUsername());
        assertEquals("test1@example.com", found.getEmail());
        assertTrue(found.verifyPassword("password", passwordEncoder));
    }

    @Test
    void findByUsername() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("test-findbyusername");
        UserDomainAggregate user = new UserDomainAggregate(userId, "findbyusername",
                PasswordDomainValueObj.fromPlainText("pass", passwordEncoder), "find@example.com", "13800138002",
                Set.of(), UserStatusDomainEnum.ACTIVE);
        userRepository.save(user);

        UserDomainAggregate found = userRepository.findByUsernameOrId("findbyusername").orElseThrow();
        TestIo.input("username", "findbyusername");
        TestIo.output("userId", found.getId().getValue());
        assertEquals(userId.getValue(), found.getId().getValue());
    }

    @Test
    void findByUserId_shouldReturnUser() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("test-findbyid");
        UserDomainAggregate user = new UserDomainAggregate(userId, "findbyid-user",
                PasswordDomainValueObj.fromPlainText("pass", passwordEncoder), "findid@example.com", "13800138003",
                Set.of(), UserStatusDomainEnum.ACTIVE);
        userRepository.save(user);

        UserDomainAggregate found = userRepository.findByUsernameOrId("test-findbyid").orElseThrow();
        TestIo.input("identifier", "test-findbyid");
        TestIo.output("username", found.getUsername());
        assertEquals("findbyid-user", found.getUsername());
    }

    @Test
    void findByUsername_shouldReturnSeededSuperAdmin() {
        UserDomainAggregate found = userRepository.findByUsernameOrId(SEEDED_ADMIN_USERNAME).orElseThrow();

        TestIo.input("username", SEEDED_ADMIN_USERNAME);
        TestIo.output("userId", found.getId().getValue());
        TestIo.output("hasSuperAdminRole", found.getRoleIds().contains(new RoleIdDomainValueObj("super.admin")));
        TestIo.output("passwordVerified", found.verifyPassword(SEEDED_ADMIN_PASSWORD, passwordEncoder));
        assertEquals(SEEDED_ADMIN_ID, found.getId().getValue());
        assertTrue(found.getRoleIds().contains(new RoleIdDomainValueObj("super.admin")));
        assertTrue(found.verifyPassword(SEEDED_ADMIN_PASSWORD, passwordEncoder));
    }

    @Test
    void existsByUsername_shouldReturnTrueForExisting() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("test-existsuser");
        UserDomainAggregate user = new UserDomainAggregate(userId, "existuser",
                PasswordDomainValueObj.fromPlainText("pass", passwordEncoder), "exist@example.com", null, Set.of(),
                UserStatusDomainEnum.ACTIVE);
        userRepository.save(user);

        TestIo.input("username", "existuser");
        TestIo.output("exists", userRepository.existsByUsername("existuser"));
        assertTrue(userRepository.existsByUsername("existuser"));
    }

    @Test
    void existsByUsername_shouldReturnFalseForNonExisting() {
        TestIo.input("username", "nonexistent");
        TestIo.output("exists", userRepository.existsByUsername("nonexistent"));
        assertFalse(userRepository.existsByUsername("nonexistent"));
    }

    @Test
    void deleteById_shouldSoftDelete() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("test-deletable");
        UserDomainAggregate user = new UserDomainAggregate(userId, "deletable",
                PasswordDomainValueObj.fromPlainText("pass", passwordEncoder), "del@example.com", null, Set.of(),
                UserStatusDomainEnum.ACTIVE);
        userRepository.save(user);

        TestIo.input("userId", "test-deletable");
        TestIo.output("foundBeforeDelete", userRepository.findById(userId).isPresent());
        assertTrue(userRepository.findById(userId).isPresent());

        userRepository.deleteById(userId);
        TestIo.output("foundAfterDelete", userRepository.findById(userId).isPresent());
        assertTrue(userRepository.findById(userId).isEmpty());
    }

    @Test
    void saveAndDelete_shouldPopulateAuditColumns() {
        LocalDateTime now = LocalDateTime.now();
        AccessToken operator = new AccessToken("op-user-1", "session-1", "operator", now, now.plusHours(1));
        TokenContext.withToken(operator, () -> {
            UserIdDomainValueObj userId = new UserIdDomainValueObj("test-audit");
            UserDomainAggregate user = new UserDomainAggregate(userId, "audituser",
                    PasswordDomainValueObj.fromPlainText("pass", passwordEncoder), "audit@example.com", null, Set.of(),
                    UserStatusDomainEnum.ACTIVE);
            userRepository.save(user);

            UserDomainAggregate found = userRepository.findById(userId).orElseThrow();
            TestIo.input("userId", "test-audit");
            TestIo.input("operator", "op-user-1");
            TestIo.output("createdAt", found.getCreatedAt());
            TestIo.output("createdBy", found.getCreatedBy());
            TestIo.output("updatedBy", found.getUpdatedBy());
            assertNotNull(found.getCreatedAt());
            assertNotNull(found.getUpdatedAt());
            assertEquals("op-user-1", found.getCreatedBy());
            assertEquals("op-user-1", found.getUpdatedBy());

            userRepository.deleteById(userId);
            UserInfraDataObj deleted = userMapper.selectById("test-audit");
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
