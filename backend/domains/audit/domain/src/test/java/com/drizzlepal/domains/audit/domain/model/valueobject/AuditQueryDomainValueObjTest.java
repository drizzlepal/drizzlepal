package com.drizzlepal.domains.audit.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class AuditQueryDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        AuditQueryDomainValueObj query = new AuditQueryDomainValueObj(1, 20,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "LOGIN", "user@x.com",
                "web", "trace-1", "异常");
        TestIo.input("page", 1);
        TestIo.output("size", query.getSize());
        assertEquals(1, query.getPage());
        assertEquals(20, query.getSize());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), query.getTimeFrom());
        assertEquals(LocalDateTime.of(2026, 1, 2, 0, 0), query.getTimeTo());
        assertEquals("LOGIN", query.getEventType());
        assertEquals("user@x.com", query.getIdentifier());
        assertEquals("web", query.getTerminal());
        assertEquals("trace-1", query.getTraceId());
        assertEquals("异常", query.getKeyword());
        assertNotNull(query.toString());
    }

    @Test
    void shouldSupportEqualsHashCode() {
        AuditQueryDomainValueObj query = new AuditQueryDomainValueObj(1, 20,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "LOGIN", "user@x.com",
                "web", "trace-1", "异常");
        AuditQueryDomainValueObj same = new AuditQueryDomainValueObj(1, 20,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "LOGIN", "user@x.com",
                "web", "trace-1", "异常");
        AuditQueryDomainValueObj diff = new AuditQueryDomainValueObj(2, 20,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "LOGIN", "user@x.com",
                "web", "trace-1", "异常");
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
