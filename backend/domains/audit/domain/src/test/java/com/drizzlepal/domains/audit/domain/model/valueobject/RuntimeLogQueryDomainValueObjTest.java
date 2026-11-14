package com.drizzlepal.domains.audit.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RuntimeLogQueryDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        RuntimeLogQueryDomainValueObj query = new RuntimeLogQueryDomainValueObj(1, 20,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "ERROR", "auth-service",
                "trace-1", "org.springframework", "失败");
        TestIo.input("page", 1);
        TestIo.output("size", query.getSize());
        assertEquals(1, query.getPage());
        assertEquals(20, query.getSize());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), query.getTimeFrom());
        assertEquals(LocalDateTime.of(2026, 1, 2, 0, 0), query.getTimeTo());
        assertEquals("ERROR", query.getLevel());
        assertEquals("auth-service", query.getService());
        assertEquals("trace-1", query.getTraceId());
        assertEquals("org.springframework", query.getLoggerKeyword());
        assertEquals("失败", query.getMessageKeyword());
        assertNotNull(query.toString());
    }

    @Test
    void shouldSupportEqualsHashCode() {
        RuntimeLogQueryDomainValueObj query = new RuntimeLogQueryDomainValueObj(1, 20,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "ERROR", "auth-service",
                "trace-1", "org.springframework", "失败");
        RuntimeLogQueryDomainValueObj same = new RuntimeLogQueryDomainValueObj(1, 20,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "ERROR", "auth-service",
                "trace-1", "org.springframework", "失败");
        RuntimeLogQueryDomainValueObj diff = new RuntimeLogQueryDomainValueObj(1, 20,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "WARN", "auth-service",
                "trace-1", "org.springframework", "失败");
        TestIo.input("page", 1);
        TestIo.output("equalsSame", query.equals(same));
        assertEquals(query, same);
        assertEquals(query.hashCode(), same.hashCode());
        assertNotEquals(query, diff);
        assertTrue(query.equals(query));
        assertFalse(query.equals(null));
        assertFalse(query.equals("x"));
    }

}
