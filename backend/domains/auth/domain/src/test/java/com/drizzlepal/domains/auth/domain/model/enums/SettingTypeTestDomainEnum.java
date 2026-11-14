package com.drizzlepal.domains.auth.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SettingTypeTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveSixSettingTypes() {
        SettingTypeDomainEnum[] values = SettingTypeDomainEnum.values();
        TestIo.input("enum", SettingTypeDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(6, values.length);
        assertEquals(SettingTypeDomainEnum.STRING, SettingTypeDomainEnum.valueOf("STRING"));
        assertEquals(SettingTypeDomainEnum.NUMBER, SettingTypeDomainEnum.valueOf("NUMBER"));
        assertEquals(SettingTypeDomainEnum.BOOLEAN, SettingTypeDomainEnum.valueOf("BOOLEAN"));
        assertEquals(SettingTypeDomainEnum.COLOR, SettingTypeDomainEnum.valueOf("COLOR"));
        assertEquals(SettingTypeDomainEnum.SELECT, SettingTypeDomainEnum.valueOf("SELECT"));
        assertEquals(SettingTypeDomainEnum.JSON, SettingTypeDomainEnum.valueOf("JSON"));
    }

}
