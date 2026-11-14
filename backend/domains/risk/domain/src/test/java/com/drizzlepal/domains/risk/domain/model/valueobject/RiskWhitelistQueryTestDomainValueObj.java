package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskWhitelistQueryTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAllArgsAndReturnGetters() {
        RiskWhitelistQueryDomainValueObj query = new RiskWhitelistQueryDomainValueObj(1, 5, "USER", "u1", "内部");
        TestIo.input("page", 1);
        TestIo.output("type", query.getType());
        assertEquals(1, query.getPage());
        assertEquals(5, query.getSize());
        assertEquals("USER", query.getType());
        assertEquals("u1", query.getValue());
        assertEquals("内部", query.getKeyword());
        assertNotNull(query.toString());
    }

}
