package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.audit.application.dto.AuditAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditEventTypeDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuditQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.AuthAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.infrastructure.AbstractAuditIntegrationTest;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 审计入库链路调试测试：分别验证直接 saveAll 和 enqueueAudit+flushPending 两条路径。
 */
class AuthAuditRepositoryDirectTest extends AbstractAuditIntegrationTest {

    @Autowired
    private AuditIngestAppService auditIngestService;

    @Autowired
    private AuthAuditRecordRepositoryDomainRepository authAuditRepository;

    @BeforeEach
    void cleanUp() {
        // 手动清理所有记录，避免跨测试累积
        authAuditRepository.deleteOccurredBefore(LocalDateTime.now().plusDays(1));
    }

    @Test
    void saveAll_and_page_shouldPersistAndQuery() {
        AuthAuditRecordDomainValueObj record = new AuthAuditRecordDomainValueObj(
                "id-direct-1", "trace-direct-1", LocalDateTime.now(),
                AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS,
                "admin", "super.admin.user", "admin",
                "sess-direct-1", "WEB", "d1", "127.0.0.1", "test-agent",
                null, null, null, null);

        authAuditRepository.saveAll(List.of(record));

        PageResult<AuthAuditRecordDomainValueObj> page = authAuditRepository
                .page(new AuditQueryDomainValueObj(1, 20, null, null,
                        AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, null, null, null, null));

        TestIo.input("eventType", AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS);
        TestIo.output("page.total", page.getTotal());
        System.out.println("DEBUG saveAll: page.total=" + page.getTotal());
        assertEquals(1, page.getTotal(), "直接保存应能查到 1 条");
        AuthAuditRecordDomainValueObj saved = page.getRecords().get(0);
        System.out.println("DEBUG saved userId=" + saved.getUserId() + " clientIp=" + saved.getClientIp()
                + " sessionId=" + saved.getSessionId());
        assertEquals("super.admin.user", saved.getUserId(), "userId 应正确持久化");
        assertEquals("127.0.0.1", saved.getClientIp(), "clientIp 应正确持久化");
        assertEquals("sess-direct-1", saved.getSessionId(), "sessionId 应正确持久化");
        assertNotNull(saved.getOccurredAt(), "发生时间不应为空");
    }

    @Test
    void enqueueAudit_flushPending_shouldPersist() {
        AuditAppDto event = new AuditAppDto("tr-debug-1", LocalDateTime.now(),
                AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, "admin", "super.admin.user", "admin",
                "sess-debug-1", "WEB", "d1", "127.0.0.1", "test-agent", null, null, null, null);

        auditIngestService.enqueueAudit(event);
        int flushed = auditIngestService.flushPending();
        TestIo.input("eventType", AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS);
        TestIo.output("flushed", flushed);
        System.out.println("DEBUG enqueueAudit: flushed=" + flushed);

        PageResult<AuthAuditRecordDomainValueObj> page = authAuditRepository
                .page(new AuditQueryDomainValueObj(1, 20, null, null,
                        AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, null, null, null, null));

        TestIo.output("page.total", page.getTotal());
        System.out.println("DEBUG enqueueAudit: page.total=" + page.getTotal());
        assertEquals(1, page.getTotal(), "enqueueAudit+flushPending 应能查到 1 条");
        AuthAuditRecordDomainValueObj saved = page.getRecords().get(0);
        System.out.println("DEBUG enqueueAudit saved userId=" + saved.getUserId()
                + " clientIp=" + saved.getClientIp() + " sessionId=" + saved.getSessionId()
                + " identifier=" + saved.getIdentifier());
        assertEquals("super.admin.user", saved.getUserId(), "userId 应正确持久化");
        assertEquals("127.0.0.1", saved.getClientIp(), "clientIp 应正确持久化");
        assertEquals("sess-debug-1", saved.getSessionId(), "sessionId 应正确持久化");
        assertNotNull(saved.getOccurredAt(), "发生时间不应为空");
    }
}
