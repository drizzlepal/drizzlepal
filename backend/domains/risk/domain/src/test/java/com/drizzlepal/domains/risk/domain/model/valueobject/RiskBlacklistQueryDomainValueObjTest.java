package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskBlacklistQueryDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAllArgsAndReturnGetters() {
        RiskBlacklistQueryDomainValueObj query = new RiskBlacklistQueryDomainValueObj(2, 10, "IP", "1.1.1.1", "攻击");
        TestIo.input("page", 2);
        TestIo.output("type", query.getType());
        assertEquals(2, query.getPage());
        assertEquals(10, query.getSize());
        assertEquals("IP", query.getType());
        assertEquals("1.1.1.1", query.getValue());
        assertEquals("攻击", query.getKeyword());
        assertNotNull(query.toString());
    }

}
