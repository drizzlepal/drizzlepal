package com.drizzlepal.domains.audit.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class OperationAuditRecordDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        OperationAuditRecordDomainValueObj record = new OperationAuditRecordDomainValueObj(
                "op-1", "trace-1", LocalDateTime.of(2026, 1, 1, 12, 0), "u1", "zhangsan", "user", "update",
                "POST", "/api/admin/users/1", "{\"name\":\"z\"}", "SUCCESS", null, "1.1.1.1",
                "Mozilla/5.0", "dev-1", 42);
        TestIo.input("id", "op-1");
        TestIo.output("action", record.getAction());
        TestIo.output("costMs", record.getCostMs());
        assertEquals("op-1", record.getId());
        assertEquals("trace-1", record.getTraceId());
        assertEquals(LocalDateTime.of(2026, 1, 1, 12, 0), record.getOccurredAt());
        assertEquals("u1", record.getUserId());
        assertEquals("zhangsan", record.getUsername());
        assertEquals("user", record.getModule());
        assertEquals("update", record.getAction());
        assertEquals("POST", record.getMethod());
        assertEquals("/api/admin/users/1", record.getPath());
        assertEquals("{\"name\":\"z\"}", record.getParamsDigest());
        assertEquals("SUCCESS", record.getResult());
        assertNull(record.getErrorCode());
        assertEquals("1.1.1.1", record.getClientIp());
        assertEquals("Mozilla/5.0", record.getUserAgent());
        assertEquals("dev-1", record.getDeviceId());
        assertEquals(42, record.getCostMs());
    }

    @Test
    void shouldSupportEqualsHashCodeAndToStringWithErrorCode() {
        OperationAuditRecordDomainValueObj record = new OperationAuditRecordDomainValueObj(
                "op-1", "trace-1", LocalDateTime.of(2026, 1, 1, 12, 0), "u1", "zhangsan", "user", "update",
                "POST", "/api/admin/users/1", "{\"name\":\"z\"}", "FAIL", "TagNotFound", "1.1.1.1",
                "Mozilla/5.0", "dev-1", 42);
        OperationAuditRecordDomainValueObj same = new OperationAuditRecordDomainValueObj(
                "op-1", "trace-1", LocalDateTime.of(2026, 1, 1, 12, 0), "u1", "zhangsan", "user", "update",
                "POST", "/api/admin/users/1", "{\"name\":\"z\"}", "FAIL", "TagNotFound", "1.1.1.1",
                "Mozilla/5.0", "dev-1", 42);
        OperationAuditRecordDomainValueObj diff = new OperationAuditRecordDomainValueObj(
                "op-2", "trace-1", LocalDateTime.of(2026, 1, 1, 12, 0), "u1", "zhangsan", "user", "update",
                "POST", "/api/admin/users/1", "{\"name\":\"z\"}", "FAIL", "TagNotFound", "1.1.1.1",
                "Mozilla/5.0", "dev-1", 42);
        // costMs 为首个比较字段，改 costMs 而保持其余一致 → 覆盖首个 && 短路分支
        OperationAuditRecordDomainValueObj diffCost = new OperationAuditRecordDomainValueObj(
                "op-1", "trace-1", LocalDateTime.of(2026, 1, 1, 12, 0), "u1", "zhangsan", "user", "update",
                "POST", "/api/admin/users/1", "{\"name\":\"z\"}", "FAIL", "TagNotFound", "1.1.1.1",
                "Mozilla/5.0", "dev-1", 99);
        TestIo.input("id", "op-1");
        TestIo.output("equalsSame", record.equals(same));
        assertEquals(record, same);
        assertEquals(record.hashCode(), same.hashCode());
        assertNotEquals(record, diff);
        assertNotEquals(record, diffCost);
        assertTrue(record.equals(record));
        assertFalse(record.equals(null));
        assertFalse(record.equals("x"));
        assertNotNull(record.toString());
    }

}
