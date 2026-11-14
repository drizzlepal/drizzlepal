package com.drizzlepal.domains.agentic.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SessionStatusTestDomainAggregate implements DomainAggregate {

    @Test
    void shouldHaveThreeStatuses() {
        SessionStatusDomainAggregate[] values = SessionStatusDomainAggregate.values();
        TestIo.input("enum", SessionStatusDomainAggregate.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(3, values.length);
        assertEquals(SessionStatusDomainAggregate.ACTIVE, SessionStatusDomainAggregate.valueOf("ACTIVE"));
        assertEquals(SessionStatusDomainAggregate.ARCHIVED, SessionStatusDomainAggregate.valueOf("ARCHIVED"));
        assertEquals(SessionStatusDomainAggregate.DELETED, SessionStatusDomainAggregate.valueOf("DELETED"));
    }

    @Test
    void shouldParseValidValuesCaseInsensitively() {
        TestIo.input("value", "active");
        TestIo.output("of-active", SessionStatusDomainAggregate.of("active").name());
        assertEquals(SessionStatusDomainAggregate.ACTIVE, SessionStatusDomainAggregate.of("active"));
        assertEquals(SessionStatusDomainAggregate.ARCHIVED, SessionStatusDomainAggregate.of("ARCHIVED"));
        assertEquals(SessionStatusDomainAggregate.DELETED, SessionStatusDomainAggregate.of("deleted"));
    }

    @Test
    void shouldReturnNullForNullOrInvalidValue() {
        TestIo.input("value", (Object) null);
        TestIo.output("of-null", "null");
        assertNull(SessionStatusDomainAggregate.of(null));
        TestIo.input("value", "INVALID");
        TestIo.output("of-invalid", "null");
        assertNull(SessionStatusDomainAggregate.of("INVALID"));
    }

    @Test
    void shouldReportStatusFlags() {
        TestIo.input("status", "ACTIVE");
        TestIo.output("isActive", SessionStatusDomainAggregate.ACTIVE.isActive());
        assertTrue(SessionStatusDomainAggregate.ACTIVE.isActive());
        assertTrue(SessionStatusDomainAggregate.ACTIVE.isUsable());
        assertFalse(SessionStatusDomainAggregate.ACTIVE.isArchived());
        assertFalse(SessionStatusDomainAggregate.ACTIVE.isDeleted());
        TestIo.output("isArchived", SessionStatusDomainAggregate.ARCHIVED.isArchived());
        assertTrue(SessionStatusDomainAggregate.ARCHIVED.isArchived());
        assertFalse(SessionStatusDomainAggregate.ARCHIVED.isUsable());
        assertFalse(SessionStatusDomainAggregate.ARCHIVED.isDeleted());
        TestIo.output("isDeleted", SessionStatusDomainAggregate.DELETED.isDeleted());
        assertTrue(SessionStatusDomainAggregate.DELETED.isDeleted());
        assertFalse(SessionStatusDomainAggregate.DELETED.isActive());
        assertFalse(SessionStatusDomainAggregate.DELETED.isUsable());
    }

}
