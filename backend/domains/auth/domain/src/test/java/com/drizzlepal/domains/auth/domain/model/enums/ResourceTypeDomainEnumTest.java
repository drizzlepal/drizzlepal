package com.drizzlepal.domains.auth.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ResourceTypeDomainEnumTest implements DomainEnum {

    @Test
    void shouldHaveFourResourceTypes() {
        ResourceTypeDomainEnum[] values = ResourceTypeDomainEnum.values();
        TestIo.input("enum", ResourceTypeDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(4, values.length);
        assertEquals(ResourceTypeDomainEnum.API, ResourceTypeDomainEnum.valueOf("API"));
        assertEquals(ResourceTypeDomainEnum.MENU, ResourceTypeDomainEnum.valueOf("MENU"));
        assertEquals(ResourceTypeDomainEnum.PAGE, ResourceTypeDomainEnum.valueOf("PAGE"));
        assertEquals(ResourceTypeDomainEnum.BUTTON, ResourceTypeDomainEnum.valueOf("BUTTON"));
    }

}
