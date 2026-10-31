package com.drizzlepal.domains.auth.infrastructure.persistence.query;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.repository.UserInfraRepository;
import com.drizzlepal.commons.test.TestIo;

class UserQueryImplIntegrationTest extends AbstractIntegrationTest {

    /**
     * 本类测试要求 users 表为空（分页总数按夹具精确断言），但集成测试共享 JVM 级静态容器， 直接清空会把 Liquibase 种子的
     * super.admin.user 一并抹掉，导致后续运行的 AuthApplicationServiceIntegrationTest
     * 登录用例「用户不存在」。快照种子用户并在 每个用例结束后恢复，保证类内语义不变、类间互不污染。
     */
    private static UserInfraDataObj seededAdmin;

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
        if (seededAdmin == null) {
            seededAdmin = userMapper.selectById("super.admin.user");
        }
        userMapper.delete(null);
    }

    @AfterEach
    void restoreSeededAdmin() {
        userMapper.delete(null);
        if (seededAdmin != null) {
            userMapper.insert(seededAdmin);
        }
    }

    private UserDomainAggregate createUser(String id, String username) {
        return new UserDomainAggregate(new UserIdDomainValueObj(id), username,
                PasswordDomainValueObj.fromPlainText("pass", passwordEncoder), username + "@example.com", null,
                Set.of(), UserStatusDomainEnum.ACTIVE);
    }

    @Test
    void findPage_shouldReturnPaginatedResults() {
        userRepository.save(createUser("query-user-1", "alpha"));
        userRepository.save(createUser("query-user-2", "bravo"));
        userRepository.save(createUser("query-user-3", "charlie"));

        var page = userRepository.findPage(1, 2, null);
        TestIo.input("page", 1);
        TestIo.input("size", 2);
        TestIo.input("keyword", (Object) null);
        TestIo.output("total", page.getTotal());
        TestIo.output("recordCount", page.getRecords().size());
        TestIo.output("page", page.getPage());
        TestIo.output("size", page.getSize());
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

        var page = userRepository.findPage(2, 2, null);
        TestIo.input("page", 2);
        TestIo.input("size", 2);
        TestIo.output("total", page.getTotal());
        TestIo.output("recordCount", page.getRecords().size());
        TestIo.output("page", page.getPage());
        assertEquals(3, page.getTotal());
        assertEquals(1, page.getRecords().size());
        assertEquals(2, page.getPage());
    }

    @Test
    void findPage_shouldFilterByKeyword() {
        userRepository.save(createUser("query-alice", "alice"));
        userRepository.save(createUser("query-bob", "bob"));
        userRepository.save(createUser("query-user-3", "charlie"));

        var page = userRepository.findPage(1, 10, "ali");
        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.input("keyword", "ali");
        TestIo.output("total", page.getTotal());
        TestIo.output("firstUsername", page.getRecords().get(0).getUsername());
        assertEquals(1, page.getTotal());
        assertEquals("alice", page.getRecords().get(0).getUsername());
    }

    @Test
    void findPage_shouldReturnEmptyForNoMatch() {
        var page = userRepository.findPage(1, 10, "nonexistent");
        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.input("keyword", "nonexistent");
        TestIo.output("total", page.getTotal());
        TestIo.output("isEmpty", page.getRecords().isEmpty());
        assertEquals(0, page.getTotal());
        assertTrue(page.getRecords().isEmpty());
    }

    @Test
    void findPage_shouldReturnAllWhenKeywordIsBlank() {
        userRepository.save(createUser("query-user-1", "alpha"));
        userRepository.save(createUser("query-user-2", "bravo"));

        var page = userRepository.findPage(1, 10, "");
        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.input("keyword", "");
        TestIo.output("total", page.getTotal());
        assertEquals(2, page.getTotal());
    }

}
