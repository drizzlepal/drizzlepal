package com.drizzlepal.domains.auth.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UpdateSettingInfraRequestTest {

    @Test
    void constructor_shouldRoundTripAllFields() {
        UpdateSettingInfraRequest request = new UpdateSettingInfraRequest(
                "setting.name", "setting description", SettingTypeDomainEnum.STRING,
                "{\"key\":\"val\"}", "placeholder", true, 1);

        TestIo.input("name", request.getName());

        assertEquals("setting.name", request.getName());
        assertEquals("setting description", request.getDescription());
        assertEquals(SettingTypeDomainEnum.STRING, request.getSettingType());
        assertEquals("{\"key\":\"val\"}", request.getOptions());
        assertEquals("placeholder", request.getPlaceholder());
        assertEquals(true, request.isRequired());
        assertEquals(1, request.getSort());
    }

    @Test
    void setters_shouldRoundTrip() {
        TestIo.input("call", "setters");
        UpdateSettingInfraRequest request = new UpdateSettingInfraRequest(
                "old.name", null, null, null, null, false, 0);
        request.setName("new.name");
        request.setRequired(true);
        request.setSort(5);
        TestIo.output("newName", request.getName());

        assertEquals("new.name", request.getName());
        assertEquals(true, request.isRequired());
        assertEquals(5, request.getSort());
    }

    @Test
    void defaults_shouldHaveDefaults() {
        TestIo.input("call", "defaults");
        UpdateSettingInfraRequest request = new UpdateSettingInfraRequest(
                null, null, null, null, null, false, 0);
        TestIo.output("required", request.isRequired());

        assertEquals(false, request.isRequired());
        assertEquals(0, request.getSort());
    }

}
