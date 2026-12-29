package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SettingValueInfraRequestTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void constructor_shouldRoundTripAllFields() throws Exception {
        JsonNode value = MAPPER.readTree("\"setting-value\"");
        SettingValueInfraRequest request = new SettingValueInfraRequest(value);

        TestIo.input("value", value.toString());

        assertEquals(value, request.getValue());
    }

    @Test
    void setters_shouldRoundTrip() throws Exception {
        TestIo.input("call", "setters");
        JsonNode value1 = MAPPER.readTree("\"old-value\"");
        JsonNode value2 = MAPPER.readTree("\"new-value\"");
        SettingValueInfraRequest request = new SettingValueInfraRequest(value1);
        request.setValue(value2);
        TestIo.output("newValue", request.getValue().toString());

        assertEquals(value2, request.getValue());
    }

    @Test
    void defaultConstructor_withNullValue_shouldBeNull() throws Exception {
        TestIo.input("call", "nullConstructor");
        SettingValueInfraRequest request = new SettingValueInfraRequest((JsonNode) null);
        TestIo.output("valueNull", request.getValue() == null);

        assertNull(request.getValue());
    }

}
