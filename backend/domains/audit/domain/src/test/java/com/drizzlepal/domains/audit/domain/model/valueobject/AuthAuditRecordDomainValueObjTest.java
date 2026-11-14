package com.drizzlepal.domains.audit.domain.model.valueobject;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class AuthAuditRecordDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        AuthAuditRecordDomainValueObj record = new AuthAuditRecordDomainValueObj(
                "r1", "trace-1", LocalDateTime.of(2026, 1, 1, 12, 0), "LOGIN", "user@x.com", "u1", "zhangsan",
                "session-1", "web", "dev-1", "1.1.1.1", "Mozilla/5.0", null, "api.admin.users.page",
                "granted", "ok");
        TestIo.input("id", "r1");
        TestIo.output("eventType", record.getEventType());
        assertEquals("r1", record.getId());
        assertEquals("trace-1", record.getTraceId());
        assertEquals(LocalDateTime.of(2026, 1, 1, 12, 0), record.getOccurredAt());
        assertEquals("LOGIN", record.getEventType());
        assertEquals("user@x.com", record.getIdentifier());
        assertEquals("u1", record.getUserId());
        assertEquals("zhangsan", record.getUsername());
        assertEquals("session-1", record.getSessionId());
        assertEquals("web", record.getTerminal());
        assertEquals("dev-1", record.getDeviceId());
        assertEquals("1.1.1.1", record.getClientIp());
        assertEquals("Mozilla/5.0", record.getUserAgent());
        assertNull(record.getFailReason());
        assertEquals("api.admin.users.page", record.getResourceId());
        assertEquals("granted", record.getResult());
        assertEquals("ok", record.getDetail());
    }

    @Test
    void shouldSupportEqualsHashCodeAndToString() {
        AuthAuditRecordDomainValueObj record = new AuthAuditRecordDomainValueObj(
                "r1", "trace-1", LocalDateTime.of(2026, 1, 1, 12, 0), "LOGIN", "user@x.com", "u1", "zhangsan",
                "session-1", "web", "dev-1", "1.1.1.1", "Mozilla/5.0", "密码错误", "api.admin.users.page",
                "denied", "detail");
        AuthAuditRecordDomainValueObj same = new AuthAuditRecordDomainValueObj(
                "r1", "trace-1", LocalDateTime.of(2026, 1, 1, 12, 0), "LOGIN", "user@x.com", "u1", "zhangsan",
                "session-1", "web", "dev-1", "1.1.1.1", "Mozilla/5.0", "密码错误", "api.admin.users.page",
                "denied", "detail");
        AuthAuditRecordDomainValueObj diff = new AuthAuditRecordDomainValueObj(
                "r2", "trace-1", LocalDateTime.of(2026, 1, 1, 12, 0), "LOGIN", "user@x.com", "u1", "zhangsan",
                "session-1", "web", "dev-1", "1.1.1.1", "Mozilla/5.0", "密码错误", "api.admin.users.page",
                "denied", "detail");
        // id 为首个比较字段，改 traceId（保持 id 一致） → 覆盖第二个 && 短路分支
        AuthAuditRecordDomainValueObj diffTrace = new AuthAuditRecordDomainValueObj(
                "r1", "trace-2", LocalDateTime.of(2026, 1, 1, 12, 0), "LOGIN", "user@x.com", "u1", "zhangsan",
                "session-1", "web", "dev-1", "1.1.1.1", "Mozilla/5.0", "密码错误", "api.admin.users.page",
                "denied", "detail");
        TestIo.input("id", "r1");
        TestIo.output("equalsSame", record.equals(same));
        assertEquals(record, same);
        assertEquals(record.hashCode(), same.hashCode());
        assertNotEquals(record, diff);
        assertNotEquals(record, diffTrace);
        assertTrue(record.equals(record));
        assertFalse(record.equals(null));
        assertFalse(record.equals("x"));
        assertNotNull(record.toString());
    }

}
