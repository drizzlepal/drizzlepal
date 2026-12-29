package com.drizzlepal.domains.auth.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CreateSettingInfraRequestTest {

    @Test
    void constructor_shouldRoundTripAllFields() {
        CreateSettingInfraRequest request = new CreateSettingInfraRequest(
                "setting.code", "设置名称", "设置描述", SettingTypeDomainEnum.STRING,
                "{\"key\":\"val\"}", "placeholder", true, 1);

        TestIo.input("code", request.getCode());

        assertEquals("setting.code", request.getCode());
        assertEquals("设置名称", request.getName());
        assertEquals("设置描述", request.getDescription());
        assertEquals(SettingTypeDomainEnum.STRING, request.getSettingType());
        assertEquals("{\"key\":\"val\"}", request.getOptions());
        assertEquals("placeholder", request.getPlaceholder());
        assertEquals(true, request.isRequired());
        assertEquals(1, request.getSort());
    }

    @Test
    void setters_shouldRoundTrip() {
        TestIo.input("call", "setters");
        CreateSettingInfraRequest request = new CreateSettingInfraRequest(
                null, null, null, null, null, null, false, 0);
        request.setCode("new.code");
        request.setRequired(true);
        request.setSort(5);
        TestIo.output("newCode", request.getCode());

        assertEquals("new.code", request.getCode());
        assertEquals(true, request.isRequired());
        assertEquals(5, request.getSort());
    }

    @Test
    void defaults_shouldHaveDefaults() {
        TestIo.input("call", "defaults");
        CreateSettingInfraRequest request = new CreateSettingInfraRequest(
                null, null, null, null, null, null, false, 0);
        TestIo.output("required", request.isRequired());

        assertEquals(false, request.isRequired());
        assertEquals(0, request.getSort());
        assertNull(request.getCode());
        assertNull(request.getName());
    }

}
