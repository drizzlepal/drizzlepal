package com.drizzlepal.commons.ai.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolCallRequestTest {

    @Test
    void defaultConstructorCreatesEmptyRequest() {
        ToolCallRequest req = new ToolCallRequest();
        assertNull(req.getId());
        assertNull(req.getName());
        assertNull(req.getArguments());
    }

    @Test
    void allArgsConstructorSetsFields() {
        ToolCallRequest req = new ToolCallRequest("call-1", "getWeather", "{\"city\":\"北京\"}");
        assertEquals("call-1", req.getId());
        assertEquals("getWeather", req.getName());
        assertEquals("{\"city\":\"北京\"}", req.getArguments());
    }

    @Test
    void settersRoundTrip() {
        ToolCallRequest req = new ToolCallRequest();
        req.setId("call-2");
        req.setName("search");
        req.setArguments("{\"q\":\"test\"}");
        assertEquals("call-2", req.getId());
        assertEquals("search", req.getName());
        assertEquals("{\"q\":\"test\"}", req.getArguments());
    }

    @Test
    void toStringContainsFields() {
        ToolCallRequest req = new ToolCallRequest("call-1", "getWeather", "{}");
        String str = req.toString();
        assertTrue(str.contains("call-1"));
        assertTrue(str.contains("getWeather"));
        assertTrue(str.contains("{}"));
    }
}
