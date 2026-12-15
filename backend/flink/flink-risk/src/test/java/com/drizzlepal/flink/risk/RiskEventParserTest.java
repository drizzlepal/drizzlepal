package com.drizzlepal.flink.risk;

import com.drizzlepal.flink.risk.model.RiskEvent;
import com.drizzlepal.flink.risk.parse.RiskEventParser;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link RiskEventParser} 单元测试：覆盖完整报文、未知字段、畸形报文与空报文。
 */
class RiskEventParserTest {

    @Test
    void parsesFullEvent() {
        String json = """
                {
                  "eventId": "e-1",
                  "eventType": "login_fail",
                  "userId": "u-1",
                  "deviceId": "d-1",
                  "sessionId": "s-1",
                  "ip": "10.0.0.1",
                  "country": "CN",
                  "city": "Hangzhou",
                  "amount": 199.5,
                  "resourceId": "r-1",
                  "action": "login",
                  "tsMs": 1700000040000,
                  "alerts": ["GEO_ANOMALY"],
                  "attributes": {"k1": "v1"}
                }
                """;
        RiskEvent event = RiskEventParser.parse(json).orElseThrow();
        assertEquals("e-1", event.getEventId());
        assertEquals(RiskEvent.TYPE_LOGIN_FAIL, event.getEventType());
        assertEquals("u-1", event.getUserId());
        assertEquals("d-1", event.getDeviceId());
        assertEquals("s-1", event.getSessionId());
        assertEquals("10.0.0.1", event.getIp());
        assertEquals("CN", event.getCountry());
        assertEquals("Hangzhou", event.getCity());
        assertEquals(199.5d, event.getAmount(), 1e-9d);
        assertEquals("r-1", event.getResourceId());
        assertEquals("login", event.getAction());
        assertEquals(1_700_000_040_000L, event.getTsMs());
        assertEquals(1, event.getAlerts().size());
        assertEquals("v1", event.getAttributes().get("k1"));
    }

    @Test
    void toleratesUnknownFields() {
        String json = """
                {"eventId": "e-2", "eventType": "LOGIN_SUCCESS", "userId": "u-1",
                 "brandNewField": {"nested": [1, 2, 3]}, "anotherOne": "ignored"}
                """;
        RiskEvent event = RiskEventParser.parse(json).orElseThrow();
        assertEquals("e-2", event.getEventId());
        assertEquals(RiskEvent.TYPE_LOGIN_SUCCESS, event.getEventType());
        assertTrue(event.getAlerts().isEmpty());
        assertNotNull(event.getAttributes());
    }

    @Test
    void fillsDefaultsForMinimalEvent() {
        RiskEvent event = RiskEventParser.parse("{\"ip\":\"10.0.0.9\"}").orElseThrow();
        assertEquals("UNKNOWN", event.getEventType());
        assertEquals("anonymous", event.getUserId());
        assertTrue(event.getTsMs() > 0L);
        assertFalse(event.getEventId().isBlank());
    }

    @Test
    void dropsMalformedJson() {
        String malformed = "{\"eventId\": \"e-3\", \"amount\": }";
        Optional<RiskEvent> parsed = RiskEventParser.parse(malformed);
        assertTrue(parsed.isEmpty());
    }

    @Test
    void dropsBlankPayload() {
        assertTrue(RiskEventParser.parse(null).isEmpty());
        assertTrue(RiskEventParser.parse("   ").isEmpty());
    }

    @Test
    void roundTripsThroughJson() {
        RiskEvent event = new RiskEvent();
        event.setEventId("e-4");
        event.setEventType(RiskEvent.TYPE_TRANSACTION);
        event.setUserId("u-9");
        event.setAmount(88.8d);
        event.setTsMs(1_700_000_040_000L);
        event.addAlert("FLAGGED");

        String json = RiskEventParser.toJson(event);
        RiskEvent restored = RiskEventParser.parse(json).orElseThrow();
        assertEquals(event, restored);
        assertEquals(event.getAlerts(), restored.getAlerts());
    }
}
