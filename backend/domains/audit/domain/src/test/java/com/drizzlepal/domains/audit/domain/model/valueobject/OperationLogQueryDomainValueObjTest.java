package com.drizzlepal.domains.audit.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class OperationLogQueryDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        OperationLogQueryDomainValueObj query = new OperationLogQueryDomainValueObj(2, 10,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "u1", "user", "update",
                "SUCCESS", "trace-1", "关键字");
        TestIo.input("page", 2);
        TestIo.output("size", query.getSize());
        assertEquals(2, query.getPage());
        assertEquals(10, query.getSize());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), query.getTimeFrom());
        assertEquals(LocalDateTime.of(2026, 1, 2, 0, 0), query.getTimeTo());
        assertEquals("u1", query.getUserId());
        assertEquals("user", query.getModule());
        assertEquals("update", query.getAction());
        assertEquals("SUCCESS", query.getResult());
        assertEquals("trace-1", query.getTraceId());
        assertEquals("关键字", query.getKeyword());
        assertNotNull(query.toString());
    }

    @Test
    void shouldSupportEqualsHashCode() {
        OperationLogQueryDomainValueObj query = new OperationLogQueryDomainValueObj(2, 10,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "u1", "user", "update",
                "SUCCESS", "trace-1", "关键字");
        OperationLogQueryDomainValueObj same = new OperationLogQueryDomainValueObj(2, 10,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "u1", "user", "update",
                "SUCCESS", "trace-1", "关键字");
        OperationLogQueryDomainValueObj diff = new OperationLogQueryDomainValueObj(2, 10,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "u2", "user", "update",
                "SUCCESS", "trace-1", "关键字");
        TestIo.input("page", 2);
        TestIo.output("equalsSame", query.equals(same));
        assertEquals(query, same);
        assertEquals(query.hashCode(), same.hashCode());
        assertNotEquals(query, diff);
        assertTrue(query.equals(query));
        assertFalse(query.equals(null));
        assertFalse(query.equals("x"));
    }

}
