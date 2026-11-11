package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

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
 * 登录与权限审计日志入库集成测试：验证 {@link AuditIngestAppService#enqueueAudit}
 * 入队后通过 {@link AuditIngestAppService#flushPending()} 批量落库，并可通过
 * {@link AuthAuditRecordRepositoryDomainRepository#page} 查询。
 */
class AuthAuditLoginIntegrationTest extends AbstractAuditIntegrationTest {

    @Autowired
    private AuditIngestAppService auditIngestService;

    @Autowired
    private AuthAuditRecordRepositoryDomainRepository authAuditRepository;

    @BeforeEach
    void cleanUp() {
        // 清理所有记录，避免跨测试累积（所有记录 occurred_at 均在 now+1d 之前）
        authAuditRepository.deleteOccurredBefore(LocalDateTime.now().plusDays(1));
    }

    @Test
    void login_success_shouldPersistAuditLog() {
        // 字段顺序：traceId, occurredAt, eventType, identifier, userId, username,
        // sessionId, terminal, deviceId, clientIp, userAgent, failReason,
        // resourceId, result, detail
        AuditAppDto event = new AuditAppDto("tr-login-success", LocalDateTime.now(),
                AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, "admin", "super.admin.user", "admin",
                "sess-123", "WEB", "d1", "127.0.0.1", "test-agent", null, null, null, null);

        auditIngestService.enqueueAudit(event);
        int flushed = auditIngestService.flushPending();
        TestIo.input("eventType", AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS);
        TestIo.output("flushed", flushed);

        PageResult<AuthAuditRecordDomainValueObj> page = authAuditRepository
                .page(new AuditQueryDomainValueObj(1, 20, null, null,
                        AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, null, null, null, null));

        TestIo.output("page.total", page.getTotal());
        assertEquals(1, page.getTotal(), "登录成功审计事件应入库 1 条");
        AuthAuditRecordDomainValueObj record = page.getRecords().get(0);
        assertEquals(AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, record.getEventType());
        assertEquals("admin", record.getIdentifier());
        assertEquals("super.admin.user", record.getUserId());
        assertEquals("admin", record.getUsername());
        assertEquals("sess-123", record.getSessionId());
        assertEquals("127.0.0.1", record.getClientIp());
        assertNotNull(record.getOccurredAt(), "发生时间不应为空");
    }

    @Test
    void login_fail_shouldPersistAuditLog() {
        AuditAppDto event = new AuditAppDto("tr-login-fail", LocalDateTime.now(),
                AuthAuditEventTypeDomainValueObj.LOGIN_FAIL, "nonexistent.user", null, null,
                "sess-fail", "WEB", null, "10.0.0.1", "ua", "用户名或密码错误", null, null, null);

        auditIngestService.enqueueAudit(event);
        auditIngestService.flushPending();

        PageResult<AuthAuditRecordDomainValueObj> page = authAuditRepository
                .page(new AuditQueryDomainValueObj(1, 20, null, null,
                        AuthAuditEventTypeDomainValueObj.LOGIN_FAIL, null, null, null, null));

        TestIo.input("eventType", AuthAuditEventTypeDomainValueObj.LOGIN_FAIL);
        TestIo.output("page.total", page.getTotal());
        assertEquals(1, page.getTotal(), "登录失败审计事件应入库 1 条");
        AuthAuditRecordDomainValueObj record = page.getRecords().get(0);
        assertEquals(AuthAuditEventTypeDomainValueObj.LOGIN_FAIL, record.getEventType());
        assertEquals("nonexistent.user", record.getIdentifier());
        assertEquals("10.0.0.1", record.getClientIp());
        assertEquals("用户名或密码错误", record.getFailReason());
    }

    @Test
    void permission_granted_shouldPersistAuditLog() {
        AuditAppDto event = new AuditAppDto("tr-perm-granted", LocalDateTime.now(),
                AuthAuditEventTypeDomainValueObj.PERMISSION_GRANTED, "super.admin.user",
                "super.admin.user", null, "sess-perm", "WEB", null, "127.0.0.1", "ua",
                null, "api.admin.users.page", "granted", "资源权限检查通过");

        auditIngestService.enqueueAudit(event);
        auditIngestService.flushPending();

        PageResult<AuthAuditRecordDomainValueObj> page = authAuditRepository
                .page(new AuditQueryDomainValueObj(1, 20, null, null,
                        AuthAuditEventTypeDomainValueObj.PERMISSION_GRANTED, null, null, null, null));

        TestIo.input("eventType", AuthAuditEventTypeDomainValueObj.PERMISSION_GRANTED);
        TestIo.output("page.total", page.getTotal());
        assertEquals(1, page.getTotal(), "权限检查通过审计事件应入库 1 条");
        AuthAuditRecordDomainValueObj record = page.getRecords().get(0);
        assertEquals(AuthAuditEventTypeDomainValueObj.PERMISSION_GRANTED, record.getEventType());
        assertEquals("api.admin.users.page", record.getResourceId());
        assertEquals("granted", record.getResult());
        assertEquals("资源权限检查通过", record.getDetail());
    }

    @Test
    void logout_shouldPersistAuditLog() {
        AuditAppDto event = new AuditAppDto("tr-logout", LocalDateTime.now(),
                AuthAuditEventTypeDomainValueObj.LOGOUT, null, null, null,
                "sess-logout", "WEB", null, "127.0.0.1", "ua", null, null, null, null);

        auditIngestService.enqueueAudit(event);
        auditIngestService.flushPending();

        PageResult<AuthAuditRecordDomainValueObj> page = authAuditRepository
                .page(new AuditQueryDomainValueObj(1, 20, null, null,
                        AuthAuditEventTypeDomainValueObj.LOGOUT, null, null, null, null));

        TestIo.input("eventType", AuthAuditEventTypeDomainValueObj.LOGOUT);
        TestIo.output("page.total", page.getTotal());
        assertEquals(1, page.getTotal(), "退出登录审计事件应入库 1 条");
        AuthAuditRecordDomainValueObj record = page.getRecords().get(0);
        assertEquals(AuthAuditEventTypeDomainValueObj.LOGOUT, record.getEventType());
        assertEquals("sess-logout", record.getSessionId());
    }
}
