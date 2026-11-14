package com.drizzlepal.domains.auth.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SettingScopeTypeDomainEnumTest implements DomainEnum {

    @Test
    void shouldHaveTwoScopeTypes() {
        SettingScopeTypeDomainEnum[] values = SettingScopeTypeDomainEnum.values();
        TestIo.input("enum", SettingScopeTypeDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(2, values.length);
        assertEquals(SettingScopeTypeDomainEnum.SYSTEM, SettingScopeTypeDomainEnum.valueOf("SYSTEM"));
        assertEquals(SettingScopeTypeDomainEnum.USER, SettingScopeTypeDomainEnum.valueOf("USER"));
    }

}
