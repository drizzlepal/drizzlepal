package com.drizzlepal.domains.audit.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RuntimeLogRecordDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        RuntimeLogRecordDomainValueObj record = new RuntimeLogRecordDomainValueObj(
                9L, LocalDateTime.of(2026, 1, 1, 12, 0), "ERROR", "trace-1", "auth-service", "org.springframework",
                "http-nio", "数据库连接失败", "java.sql.SQLException: ...", "dev-1");
        TestIo.input("id", 9L);
        TestIo.output("level", record.getLevel());
        TestIo.output("message", record.getMessage());
        assertEquals(9L, record.getId());
        assertEquals(LocalDateTime.of(2026, 1, 1, 12, 0), record.getOccurredAt());
        assertEquals("ERROR", record.getLevel());
        assertEquals("trace-1", record.getTraceId());
        assertEquals("auth-service", record.getService());
        assertEquals("org.springframework", record.getLogger());
        assertEquals("http-nio", record.getThread());
        assertEquals("数据库连接失败", record.getMessage());
        assertEquals("java.sql.SQLException: ...", record.getException());
        assertEquals("dev-1", record.getDeviceId());
    }

    @Test
    void shouldSupportEqualsHashCodeAndToString() {
        RuntimeLogRecordDomainValueObj record = new RuntimeLogRecordDomainValueObj(
                9L, LocalDateTime.of(2026, 1, 1, 12, 0), "ERROR", "trace-1", "auth-service", "org.springframework",
                "http-nio", "数据库连接失败", "java.sql.SQLException: ...", "dev-1");
        RuntimeLogRecordDomainValueObj same = new RuntimeLogRecordDomainValueObj(
                9L, LocalDateTime.of(2026, 1, 1, 12, 0), "ERROR", "trace-1", "auth-service", "org.springframework",
                "http-nio", "数据库连接失败", "java.sql.SQLException: ...", "dev-1");
        RuntimeLogRecordDomainValueObj diff = new RuntimeLogRecordDomainValueObj(
                10L, LocalDateTime.of(2026, 1, 1, 12, 0), "ERROR", "trace-1", "auth-service", "org.springframework",
                "http-nio", "数据库连接失败", "java.sql.SQLException: ...", "dev-1");
        // id 为首个比较字段，改 traceId（保持 id 一致） → 覆盖第二个 && 短路分支
        RuntimeLogRecordDomainValueObj diffTrace = new RuntimeLogRecordDomainValueObj(
                9L, LocalDateTime.of(2026, 1, 1, 12, 0), "ERROR", "trace-2", "auth-service", "org.springframework",
                "http-nio", "数据库连接失败", "java.sql.SQLException: ...", "dev-1");
        TestIo.input("id", 9L);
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
