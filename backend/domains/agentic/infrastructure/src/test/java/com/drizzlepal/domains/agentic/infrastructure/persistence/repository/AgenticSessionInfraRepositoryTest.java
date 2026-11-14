package com.drizzlepal.domains.agentic.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionStatusDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.SessionInfraDataObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.mapper.AgenticSessionInfraMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 会话仓储实现测试。 */
class AgenticSessionInfraRepositoryTest {

    @Test
    void save_shouldGenerateIdWhenEmpty() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        when(mapper.selectById(any())).thenReturn(null);

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));
        SessionDomainAggregate session = new SessionDomainAggregate(sessionId, "新会话",
                new ProviderIdDomainValueObj(UUID.fromString("22222222-2222-2222-2222-222222222222")), "gpt-4",
                "user-1", SessionStatusDomainAggregate.ACTIVE, 0);
        session.markCreated("user-1");

        TestIo.input("sessionTitle", "新会话");
        TestIo.input("operatorId", "user-1");

        SessionDomainAggregate result = repo.save(session);

        TestIo.output("resultId", result.getId().getValue().toString());
        TestIo.output("resultTitle", result.getTitle());

        assertNotNull(result);
        assertNotNull(result.getId().getValue());
        assertEquals("新会话", result.getTitle());
        verify(mapper).insert(any(SessionInfraDataObj.class));
    }

    @Test
    void save_shouldUpdateWhenIdExists() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        SessionInfraDataObj existed = new SessionInfraDataObj();
        existed.setId("11111111-1111-1111-1111-111111111111");
        existed.setDeleted(false);
        when(mapper.selectById(eq("11111111-1111-1111-1111-111111111111"))).thenReturn(existed);

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));
        SessionDomainAggregate session = new SessionDomainAggregate(sessionId, "更新会话",
                new ProviderIdDomainValueObj(UUID.fromString("22222222-2222-2222-2222-222222222222")), "gpt-4",
                "user-1", SessionStatusDomainAggregate.ACTIVE, 0);
        session.markCreated("user-1");
        session.markUpdated("user-1");

        TestIo.input("sessionTitle", "更新会话");

        SessionDomainAggregate result = repo.save(session);

        TestIo.output("resultTitle", result.getTitle());

        assertNotNull(result);
        assertEquals("更新会话", result.getTitle());
        verify(mapper).updateById(any(SessionInfraDataObj.class));
    }

    @Test
    void findById_whenExists_shouldReturnSession() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        SessionInfraDataObj doObj = new SessionInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setTitle("测试会话");
        doObj.setProviderId("22222222-2222-2222-2222-222222222222");
        doObj.setModel("gpt-4");
        doObj.setUserId("user-1");
        doObj.setStatus("ACTIVE");
        doObj.setMessageCount(1);
        doObj.setDeleted(false);
        when(mapper.selectById(eq("11111111-1111-1111-1111-111111111111"))).thenReturn(doObj);

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        SessionIdDomainValueObj id = new SessionIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));

        TestIo.input("sessionId", id.getValue().toString());

        Optional<SessionDomainAggregate> result = repo.findById(id);

        TestIo.output("found", result.isPresent());

        assertTrue(result.isPresent());
        assertEquals("测试会话", result.get().getTitle());
    }

    @Test
    void findById_whenNotExists_shouldReturnEmpty() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        when(mapper.selectById(eq("99999999-9999-9999-9999-999999999999"))).thenReturn(null);

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        SessionIdDomainValueObj id = new SessionIdDomainValueObj(
                UUID.fromString("99999999-9999-9999-9999-999999999999"));

        TestIo.input("sessionId", id.getValue().toString());

        Optional<SessionDomainAggregate> result = repo.findById(id);

        TestIo.output("found", result.isPresent());

        assertFalse(result.isPresent());
    }

    @Test
    void findByUserId_shouldReturnSessionsForUser() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        SessionInfraDataObj doObj = new SessionInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setTitle("会话一");
        doObj.setProviderId("22222222-2222-2222-2222-222222222222");
        doObj.setUserId("user-1");
        doObj.setStatus("ACTIVE");
        doObj.setDeleted(false);
        when(mapper.selectList(any())).thenReturn(List.of(doObj));

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        TestIo.input("userId", "user-1");

        List<SessionDomainAggregate> results = repo.findByUserId("user-1");

        TestIo.output("resultCount", results.size());

        assertEquals(1, results.size());
        assertEquals("会话一", results.get(0).getTitle());
    }

    @Test
    void findActiveByUserId_shouldReturnActiveSessions() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        SessionInfraDataObj doObj = new SessionInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setTitle("活跃会话");
        doObj.setProviderId("22222222-2222-2222-2222-222222222222");
        doObj.setUserId("user-1");
        doObj.setStatus("ACTIVE");
        doObj.setDeleted(false);
        when(mapper.selectList(any())).thenReturn(List.of(doObj));

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        TestIo.input("userId", "user-1");
        TestIo.input("limit", 10);

        List<SessionDomainAggregate> results = repo.findActiveByUserId("user-1", 10);

        TestIo.output("resultCount", results.size());

        assertEquals(1, results.size());
        assertEquals("活跃会话", results.get(0).getTitle());
    }

    @Test
    void findPageByUserId_withStatus_shouldFilterByStatus() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        SessionInfraDataObj doObj = new SessionInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setTitle("分页会话");
        doObj.setProviderId("22222222-2222-2222-2222-222222222222");
        doObj.setUserId("user-1");
        doObj.setStatus("ACTIVE");
        doObj.setDeleted(false);
        Page<SessionInfraDataObj> pageResult = new Page<>(1, 20);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        TestIo.input("userId", "user-1");
        TestIo.input("status", "ACTIVE");

        com.drizzlepal.domains.common.domain.repository.PageResult<SessionDomainAggregate> result =
                repo.findPageByUserId("user-1", 1, 20, SessionStatusDomainAggregate.ACTIVE);

        TestIo.output("total", result.getTotal());
        TestIo.output("recordCount", result.getRecords().size());

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
    }

    @Test
    void findPageByUserId_withoutStatus_shouldNotFilterByStatus() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        SessionInfraDataObj doObj = new SessionInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setTitle("分页会话");
        doObj.setProviderId("22222222-2222-2222-2222-222222222222");
        doObj.setUserId("user-1");
        doObj.setStatus("ACTIVE");
        doObj.setDeleted(false);
        Page<SessionInfraDataObj> pageResult = new Page<>(1, 20);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        TestIo.input("userId", "user-1");
        TestIo.input("status", "null");

        com.drizzlepal.domains.common.domain.repository.PageResult<SessionDomainAggregate> result =
                repo.findPageByUserId("user-1", 1, 20, null);

        TestIo.output("total", result.getTotal());

        assertEquals(1, result.getTotal());
    }

    @Test
    void findByProviderId_shouldReturnSessionsForProvider() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        SessionInfraDataObj doObj = new SessionInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setTitle("提供商会话");
        doObj.setProviderId("22222222-2222-2222-2222-222222222222");
        doObj.setUserId("user-1");
        doObj.setStatus("ACTIVE");
        doObj.setDeleted(false);
        when(mapper.selectList(any())).thenReturn(List.of(doObj));

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        TestIo.input("providerId", "provider-1");

        List<SessionDomainAggregate> results = repo.findByProviderId("provider-1");

        TestIo.output("resultCount", results.size());

        assertEquals(1, results.size());
        assertEquals("提供商会话", results.get(0).getTitle());
    }

    @Test
    void countActiveByUserId_shouldReturnCount() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        when(mapper.selectCount(any())).thenReturn(3L);

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        TestIo.input("userId", "user-1");

        long count = repo.countActiveByUserId("user-1");

        TestIo.output("count", count);

        assertEquals(3, count);
    }

    @Test
    void deleteById_whenExists_shouldMarkDeleted() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        SessionInfraDataObj doObj = new SessionInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setDeleted(false);
        when(mapper.selectById(eq("11111111-1111-1111-1111-111111111111"))).thenReturn(doObj);

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        SessionIdDomainValueObj id = new SessionIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));

        TestIo.input("sessionId", id.getValue().toString());

        repo.deleteById(id);

        TestIo.output("deleted", true);

        assertTrue(doObj.getDeleted());
        assertNotNull(doObj.getDeletedAt());
        verify(mapper).updateById(any(SessionInfraDataObj.class));
    }

    @Test
    void deleteById_whenNotExists_shouldDoNothing() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        when(mapper.selectById(eq("99999999-9999-9999-9999-999999999999"))).thenReturn(null);

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        SessionIdDomainValueObj id = new SessionIdDomainValueObj(
                UUID.fromString("99999999-9999-9999-9999-999999999999"));

        TestIo.input("sessionId", id.getValue().toString());

        repo.deleteById(id);

        TestIo.output("deleted", false);

        verify(mapper, org.mockito.Mockito.never()).updateById(any(SessionInfraDataObj.class));
    }

    @Test
    void hardDeleteById_shouldDeleteFromDatabase() {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);

        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        SessionIdDomainValueObj id = new SessionIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));

        TestIo.input("sessionId", id.getValue().toString());

        repo.hardDeleteById(id);

        TestIo.output("hardDeleted", true);

        verify(mapper).deleteById(eq("11111111-1111-1111-1111-111111111111"));
    }

    @Test
    void beforeCreate_shouldSetDefaultStatusAndMessageCount() throws Exception {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        SessionInfraDataObj sessionDO = new SessionInfraDataObj();
        sessionDO.setId("11111111-1111-1111-1111-111111111111");
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);

        TestIo.input("sessionId", sessionDO.getId());

        java.lang.reflect.Method method = AgenticSessionInfraRepository.class.getDeclaredMethod("beforeCreate",
                SessionInfraDataObj.class, LocalDateTime.class);
        method.setAccessible(true);
        method.invoke(repo, sessionDO, now);

        TestIo.output("status", sessionDO.getStatus());
        TestIo.output("messageCount", sessionDO.getMessageCount());

        assertEquals("ACTIVE", sessionDO.getStatus());
        assertEquals(0, sessionDO.getMessageCount());
    }

    @Test
    void beforeCreate_whenStatusAndCountSet_shouldNotOverride() throws Exception {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        SessionInfraDataObj sessionDO = new SessionInfraDataObj();
        sessionDO.setId("11111111-1111-1111-1111-111111111111");
        sessionDO.setStatus("ARCHIVED");
        sessionDO.setMessageCount(5);
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);

        TestIo.input("sessionId", sessionDO.getId());

        java.lang.reflect.Method method = AgenticSessionInfraRepository.class.getDeclaredMethod("beforeCreate",
                SessionInfraDataObj.class, LocalDateTime.class);
        method.setAccessible(true);
        method.invoke(repo, sessionDO, now);

        TestIo.output("status", sessionDO.getStatus());
        TestIo.output("messageCount", sessionDO.getMessageCount());

        assertEquals("ARCHIVED", sessionDO.getStatus());
        assertEquals(5, sessionDO.getMessageCount());
    }

    @Test
    void beforeUpdate_shouldBeNoOp() throws Exception {
        AgenticSessionInfraMapper mapper = mock(AgenticSessionInfraMapper.class);
        AgenticSessionInfraRepository repo = new AgenticSessionInfraRepository(mapper);

        SessionInfraDataObj existed = new SessionInfraDataObj();
        existed.setId("11111111-1111-1111-1111-111111111111");
        SessionInfraDataObj current = new SessionInfraDataObj();
        current.setId("11111111-1111-1111-1111-111111111111");
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);

        TestIo.input("sessionId", current.getId());

        java.lang.reflect.Method method = AgenticSessionInfraRepository.class.getDeclaredMethod("beforeUpdate",
                SessionInfraDataObj.class, SessionInfraDataObj.class, LocalDateTime.class);
        method.setAccessible(true);
        method.invoke(repo, existed, current, now);

        TestIo.output("noOp", "completed");

        assertNotNull(current.getId());
    }
}
