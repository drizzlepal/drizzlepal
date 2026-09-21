package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenContext;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleMapper;
import com.drizzlepal.commons.test.TestIo;

class UserRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    private static final String SEEDED_ADMIN_ID = "super.admin.user";

    private static final String SEEDED_ADMIN_USERNAME = "admin";

    private static final String SEEDED_ADMIN_PASSWORD = "Admin@123456";

    @Autowired
    private UserRepositoryImpl userRepository;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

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
        UserId userId = new UserId("test-user-1");
        User user = new User(userId, "testuser1", Password.fromPlainText("password", passwordEncoder),
                "test1@example.com", "13800138001", Set.of(new RoleId("role-1")), UserStatus.ACTIVE);
        userRepository.save(user);

        User found = userRepository.findById(userId).orElseThrow();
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
        UserId userId = new UserId("test-findbyusername");
        User user = new User(userId, "findbyusername", Password.fromPlainText("pass", passwordEncoder),
                "find@example.com", "13800138002", Set.of(), UserStatus.ACTIVE);
        userRepository.save(user);

        User found = userRepository.findByUsernameOrId("findbyusername").orElseThrow();
        TestIo.input("username", "findbyusername");
        TestIo.output("userId", found.getId().getValue());
        assertEquals(userId.getValue(), found.getId().getValue());
    }

    @Test
    void findByUserId_shouldReturnUser() {
        UserId userId = new UserId("test-findbyid");
        User user = new User(userId, "findbyid-user", Password.fromPlainText("pass", passwordEncoder),
                "findid@example.com", "13800138003", Set.of(), UserStatus.ACTIVE);
        userRepository.save(user);

        User found = userRepository.findByUsernameOrId("test-findbyid").orElseThrow();
        TestIo.input("identifier", "test-findbyid");
        TestIo.output("username", found.getUsername());
        assertEquals("findbyid-user", found.getUsername());
    }

    @Test
    void findByUsername_shouldReturnSeededSuperAdmin() {
        User found = userRepository.findByUsernameOrId(SEEDED_ADMIN_USERNAME).orElseThrow();

        TestIo.input("username", SEEDED_ADMIN_USERNAME);
        TestIo.output("userId", found.getId().getValue());
        TestIo.output("hasSuperAdminRole", found.getRoleIds().contains(new RoleId("super.admin")));
        TestIo.output("passwordVerified", found.verifyPassword(SEEDED_ADMIN_PASSWORD, passwordEncoder));
        assertEquals(SEEDED_ADMIN_ID, found.getId().getValue());
        assertTrue(found.getRoleIds().contains(new RoleId("super.admin")));
        assertTrue(found.verifyPassword(SEEDED_ADMIN_PASSWORD, passwordEncoder));
    }

    @Test
    void existsByUsername_shouldReturnTrueForExisting() {
        UserId userId = new UserId("test-existsuser");
        User user = new User(userId, "existuser", Password.fromPlainText("pass", passwordEncoder), "exist@example.com",
                null, Set.of(), UserStatus.ACTIVE);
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
        UserId userId = new UserId("test-deletable");
        User user = new User(userId, "deletable", Password.fromPlainText("pass", passwordEncoder), "del@example.com",
                null, Set.of(), UserStatus.ACTIVE);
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
            UserId userId = new UserId("test-audit");
            User user = new User(userId, "audituser", Password.fromPlainText("pass", passwordEncoder),
                    "audit@example.com", null, Set.of(), UserStatus.ACTIVE);
            userRepository.save(user);

            User found = userRepository.findById(userId).orElseThrow();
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
            UserDO deleted = userMapper.selectById("test-audit");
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
