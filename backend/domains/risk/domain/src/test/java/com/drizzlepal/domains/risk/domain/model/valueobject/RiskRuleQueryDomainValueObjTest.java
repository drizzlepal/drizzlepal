package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskRuleQueryDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAllArgsAndReturnGetters() {
        RiskRuleQueryDomainValueObj query = new RiskRuleQueryDomainValueObj(1, 10, "R1", "高频登录", "LOGIN", "ACTIVE",
                "关键字");
        TestIo.input("page", 1);
        TestIo.output("scene", query.getScene());
        assertEquals(1, query.getPage());
        assertEquals(10, query.getSize());
        assertEquals("R1", query.getCode());
        assertEquals("高频登录", query.getName());
        assertEquals("LOGIN", query.getScene());
        assertEquals("ACTIVE", query.getStatus());
        assertEquals("关键字", query.getKeyword());
        assertNotNull(query.toString());
    }

}
