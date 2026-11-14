package com.drizzlepal.domains.risk.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskDecisionTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveThreeDecisionsWithLabels() {
        RiskDecisionDomainEnum[] values = RiskDecisionDomainEnum.values();
        TestIo.input("enum", RiskDecisionDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(3, values.length);
        assertEquals("放行", RiskDecisionDomainEnum.PASS.getLabel());
        assertEquals("拒绝", RiskDecisionDomainEnum.BLOCK.getLabel());
        assertEquals("待核验", RiskDecisionDomainEnum.CHALLENGE.getLabel());
        assertEquals(RiskDecisionDomainEnum.PASS, RiskDecisionDomainEnum.valueOf("PASS"));
        assertEquals(RiskDecisionDomainEnum.BLOCK, RiskDecisionDomainEnum.valueOf("BLOCK"));
        assertEquals(RiskDecisionDomainEnum.CHALLENGE, RiskDecisionDomainEnum.valueOf("CHALLENGE"));
    }

}
