package com.drizzlepal.domains.port.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class PortCategoryDomainEnumTest implements DomainEnum {

    @Test
    void shouldHaveFourCategories() {
        PortCategoryDomainEnum[] values = PortCategoryDomainEnum.values();
        TestIo.input("enum", PortCategoryDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(4, values.length);
        assertEquals(PortCategoryDomainEnum.CRYPTO, PortCategoryDomainEnum.valueOf("CRYPTO"));
        assertEquals(PortCategoryDomainEnum.ENCODING, PortCategoryDomainEnum.valueOf("ENCODING"));
        assertEquals(PortCategoryDomainEnum.HTTP, PortCategoryDomainEnum.valueOf("HTTP"));
        assertEquals(PortCategoryDomainEnum.CRAWLER, PortCategoryDomainEnum.valueOf("CRAWLER"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> PortCategoryDomainEnum.valueOf("INVALID"));
    }

}
