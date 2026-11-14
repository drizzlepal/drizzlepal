package com.drizzlepal.domains.port.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class PortTypeTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveTwoTypes() {
        PortTypeDomainEnum[] values = PortTypeDomainEnum.values();
        TestIo.input("enum", PortTypeDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(2, values.length);
        assertEquals(PortTypeDomainEnum.INTERNAL, PortTypeDomainEnum.valueOf("INTERNAL"));
        assertEquals(PortTypeDomainEnum.EXTERNAL, PortTypeDomainEnum.valueOf("EXTERNAL"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> PortTypeDomainEnum.valueOf("INVALID"));
    }

}
