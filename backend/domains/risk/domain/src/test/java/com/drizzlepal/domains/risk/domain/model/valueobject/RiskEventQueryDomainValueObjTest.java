package com.drizzlepal.domains.risk.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskEventQueryDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAllArgsAndReturnGetters() {
        RiskEventQueryDomainValueObj query = new RiskEventQueryDomainValueObj(1, 20,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "LOGIN", "HIGH", "BLOCK", "u1",
                "user@x.com", "trace-1", "异常");
        TestIo.input("page", 1);
        TestIo.output("size", query.getSize());
        assertEquals(1, query.getPage());
        assertEquals(20, query.getSize());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), query.getTimeFrom());
        assertEquals(LocalDateTime.of(2026, 1, 2, 0, 0), query.getTimeTo());
        assertEquals("LOGIN", query.getScene());
        assertEquals("HIGH", query.getRiskLevel());
        assertEquals("BLOCK", query.getDecision());
        assertEquals("u1", query.getUserId());
        assertEquals("user@x.com", query.getIdentifier());
        assertEquals("trace-1", query.getTraceId());
        assertEquals("异常", query.getKeyword());
        assertNotNull(query.toString());
    }

}
