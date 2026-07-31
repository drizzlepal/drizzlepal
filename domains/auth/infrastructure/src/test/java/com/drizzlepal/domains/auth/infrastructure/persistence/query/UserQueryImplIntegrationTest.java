package com.drizzlepal.domains.auth.infrastructure.persistence.query;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.repository.UserRepositoryImpl;

class UserQueryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private UserQueryImpl userQuery;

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
        userRoleMapper.deleteByUserId("query-user-1");
        userRoleMapper.deleteByUserId("query-user-2");
        userRoleMapper.deleteByUserId("query-user-3");
        userRoleMapper.deleteByUserId("query-alice");
        userRoleMapper.deleteByUserId("query-bob");
        userMapper.deleteById("query-user-1");
        userMapper.deleteById("query-user-2");
        userMapper.deleteById("query-user-3");
        userMapper.deleteById("query-alice");
        userMapper.deleteById("query-bob");
    }

    private User createUser(String id, String username) {
        return new User(new UserId(id), username, Password.fromPlainText("pass", passwordEncoder),
                username + "@example.com", null, Set.of(), UserStatus.ACTIVE);
    }

    @Test
    void findPage_shouldReturnPaginatedResults() {
        userRepository.save(createUser("query-user-1", "alpha"));
        userRepository.save(createUser("query-user-2", "bravo"));
        userRepository.save(createUser("query-user-3", "charlie"));

        var page = userQuery.findPage(1, 2, null);
        assertEquals(3, page.getTotal());
        assertEquals(2, page.getRecords().size());
        assertEquals(1, page.getPage());
        assertEquals(2, page.getSize());
    }

    @Test
    void findPage_shouldReturnSecondPage() {
        userRepository.save(createUser("query-user-1", "alpha"));
        userRepository.save(createUser("query-user-2", "bravo"));
        userRepository.save(createUser("query-user-3", "charlie"));

        var page = userQuery.findPage(2, 2, null);
        assertEquals(3, page.getTotal());
        assertEquals(1, page.getRecords().size());
        assertEquals(2, page.getPage());
    }

    @Test
    void findPage_shouldFilterByKeyword() {
        userRepository.save(createUser("query-alice", "alice"));
        userRepository.save(createUser("query-bob", "bob"));
        userRepository.save(createUser("query-user-3", "charlie"));

        var page = userQuery.findPage(1, 10, "ali");
        assertEquals(1, page.getTotal());
        assertEquals("alice", page.getRecords().get(0).getUsername());
    }

    @Test
    void findPage_shouldReturnEmptyForNoMatch() {
        var page = userQuery.findPage(1, 10, "nonexistent");
        assertEquals(0, page.getTotal());
        assertTrue(page.getRecords().isEmpty());
    }

    @Test
    void findPage_shouldReturnAllWhenKeywordIsBlank() {
        userRepository.save(createUser("query-user-1", "alpha"));
        userRepository.save(createUser("query-user-2", "bravo"));

        var page = userQuery.findPage(1, 10, "");
        assertEquals(2, page.getTotal());
    }

}
