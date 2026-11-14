package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeTypeDomainEnum;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SettingValueTestDomainAggregate implements DomainAggregate {

    @Test
    void shouldConstructSystemScopeValue() {
        SettingValueDomainAggregate value = new SettingValueDomainAggregate("sv-1", "setting-1",
                SettingScopeTypeDomainEnum.SYSTEM, null, "dark");
        TestIo.input("scopeType", "SYSTEM");
        TestIo.output("value", value.getValue());
        assertEquals("sv-1", value.getId());
        assertEquals("setting-1", value.getSettingId());
        assertEquals(SettingScopeTypeDomainEnum.SYSTEM, value.getScopeType());
        assertNull(value.getScopeId());
        assertEquals("dark", value.getValue());
    }

    @Test
    void shouldConstructUserScopeValue() {
        SettingValueDomainAggregate value = new SettingValueDomainAggregate("sv-1", "setting-1",
                SettingScopeTypeDomainEnum.USER, "user-1", " red ");
        TestIo.input("scopeId", "user-1");
        TestIo.output("scopeId", value.getScopeId());
        assertEquals("user-1", value.getScopeId());
        assertEquals("red", value.getValue());
    }

    @Test
    void shouldThrowWhenRequiredFieldsAreMissing() {
        TestIo.input("id", (Object) null);
        TestIo.output("exceptionId", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SettingValueDomainAggregate(null, "s1",
                SettingScopeTypeDomainEnum.SYSTEM, null, "v"));
        TestIo.input("settingId", " ");
        TestIo.output("exceptionSettingId", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SettingValueDomainAggregate("sv", " ",
                SettingScopeTypeDomainEnum.SYSTEM, null, "v"));
        TestIo.input("scopeType", (Object) null);
        TestIo.output("exceptionScopeType", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new SettingValueDomainAggregate("sv", "s1", null, null, "v"));
    }

    @Test
    void shouldThrowWhenUserScopeWithoutScopeId() {
        TestIo.input("scopeType", "USER");
        TestIo.input("scopeId", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SettingValueDomainAggregate("sv", "s1",
                SettingScopeTypeDomainEnum.USER, null, "v"));
    }

    @Test
    void shouldNormalizeValue() {
        SettingValueDomainAggregate value = new SettingValueDomainAggregate("sv", "s1",
                SettingScopeTypeDomainEnum.SYSTEM, null, "  v  ");
        value.setValue("   ");
        TestIo.input("value", "   ");
        TestIo.output("blankValue", value.getValue());
        assertNull(value.getValue());
        value.setValue(null);
        TestIo.input("value", (Object) null);
        TestIo.output("nullValue", "null");
        assertNull(value.getValue());
        value.setValue(" x ");
        TestIo.input("value", " x ");
        TestIo.output("trimmedValue", value.getValue());
        assertEquals("x", value.getValue());
    }

}
