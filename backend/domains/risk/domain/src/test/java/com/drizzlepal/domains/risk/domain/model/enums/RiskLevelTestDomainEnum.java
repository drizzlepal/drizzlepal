package com.drizzlepal.domains.risk.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskLevelTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveFourLevelsWithLabels() {
        RiskLevelDomainEnum[] values = RiskLevelDomainEnum.values();
        TestIo.input("enum", RiskLevelDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(4, values.length);
        assertEquals("低风险", RiskLevelDomainEnum.LOW.getLabel());
        assertEquals("中风险", RiskLevelDomainEnum.MEDIUM.getLabel());
        assertEquals("高风险", RiskLevelDomainEnum.HIGH.getLabel());
        assertEquals("极高风险", RiskLevelDomainEnum.CRITICAL.getLabel());
        assertEquals(RiskLevelDomainEnum.LOW, RiskLevelDomainEnum.valueOf("LOW"));
        assertEquals(RiskLevelDomainEnum.MEDIUM, RiskLevelDomainEnum.valueOf("MEDIUM"));
        assertEquals(RiskLevelDomainEnum.HIGH, RiskLevelDomainEnum.valueOf("HIGH"));
        assertEquals(RiskLevelDomainEnum.CRITICAL, RiskLevelDomainEnum.valueOf("CRITICAL"));
    }

}
