package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleMapper;

class UserRepositoryImplIntegrationTest extends AbstractIntegrationTest {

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
        userRoleMapper.deleteByUserId("test-existsuser");
        userRoleMapper.deleteByUserId("test-deletable");
        userMapper.deleteById("test-user-1");
        userMapper.deleteById("test-user-2");
        userMapper.deleteById("test-findbyusername");
        userMapper.deleteById("test-existsuser");
        userMapper.deleteById("test-deletable");
    }

    @Test
    void saveAndFindById() {
        UserId userId = new UserId("test-user-1");
        User user = new User(userId, "testuser1", Password.fromPlainText("password", passwordEncoder),
                "test1@example.com", "13800138001", Set.of(new RoleId("role-1")), UserStatus.ACTIVE);
        userRepository.save(user);

        User found = userRepository.findById(userId).orElseThrow();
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

        User found = userRepository.findByUsername("findbyusername").orElseThrow();
        assertEquals(userId.getValue(), found.getId().getValue());
    }

    @Test
    void existsByUsername_shouldReturnTrueForExisting() {
        UserId userId = new UserId("test-existsuser");
        User user = new User(userId, "existuser", Password.fromPlainText("pass", passwordEncoder), "exist@example.com",
                null, Set.of(), UserStatus.ACTIVE);
        userRepository.save(user);

        assertTrue(userRepository.existsByUsername("existuser"));
    }

    @Test
    void existsByUsername_shouldReturnFalseForNonExisting() {
        assertFalse(userRepository.existsByUsername("nonexistent"));
    }

    @Test
    void deleteById_shouldSoftDelete() {
        UserId userId = new UserId("test-deletable");
        User user = new User(userId, "deletable", Password.fromPlainText("pass", passwordEncoder), "del@example.com",
                null, Set.of(), UserStatus.ACTIVE);
        userRepository.save(user);

        assertTrue(userRepository.findById(userId).isPresent());

        userRepository.deleteById(userId);
        assertTrue(userRepository.findById(userId).isEmpty());
    }

}
