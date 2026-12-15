package com.drizzlepal.flink.audit;

import com.drizzlepal.flink.audit.model.AuditEvent;
import com.drizzlepal.flink.audit.parse.AuditEventParser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link AuditEventParser} 单元测试：覆盖四类审计事件的解析、缺失字段补齐与非法报文丢弃。
 */
class AuditEventParserTest {

    /** 统一使用的测试时间戳。 */
    private static final long TS = 1700000000000L;

    @Test
    void parsesCompleteOperationEvent() {
        String json = "{\"eventId\":\"e1\",\"category\":\"OPERATION\",\"module\":\"tag\","
                + "\"action\":\"CREATE_TAG\",\"userId\":\"u1\",\"tenantId\":\"t1\",\"ip\":\"10.0.0.1\","
                + "\"resourceId\":\"r1\",\"level\":\"INFO\",\"success\":true,\"latencyMs\":12,"
                + "\"message\":\"create tag\",\"tsMs\":" + TS + ",\"attributes\":{\"channel\":\"web\"}}";

        AuditEvent event = AuditEventParser.parse(json);

        assertNotNull(event);
        assertEquals("e1", event.getEventId());
        assertEquals(AuditEvent.CATEGORY_OPERATION, event.getCategory());
        assertEquals("tag", event.getModule());
        assertEquals("CREATE_TAG", event.getAction());
        assertEquals("u1", event.getUserId());
        assertEquals("t1", event.getTenantId());
        assertEquals("10.0.0.1", event.getIp());
        assertEquals("r1", event.getResourceId());
        assertEquals(AuditEvent.LEVEL_INFO, event.getLevel());
        assertTrue(event.isSuccess());
        assertEquals(12L, event.getLatencyMs());
        assertEquals(TS, event.getTsMs());
        assertEquals("web", event.getAttributes().get("channel"));
    }

    @Test
    void infersAuthCategoryFromTopicHint() {
        String json = "{\"eventId\":\"e2\",\"module\":\"auth\",\"action\":\"LOGIN\",\"userId\":\"u2\","
                + "\"success\":false,\"reason\":\"invalid credentials\",\"tsMs\":" + TS + "}";

        AuditEvent event = AuditEventParser.parse(json, "drizzlepal.audit.auth");

        assertNotNull(event);
        assertEquals(AuditEvent.CATEGORY_AUTH, event.getCategory());
        assertFalse(event.isSuccess());
        assertEquals(AuditEvent.LEVEL_WARN, event.getLevel());
        assertEquals("u2", event.getResourceId());
    }

    @Test
    void infersRuntimeCategoryFromLevelAndMessage() {
        String json = "{\"level\":\"ERROR\",\"message\":\"NullPointerException at com.drizzlepal.Tag\","
                + "\"tsMs\":" + TS + "}";

        AuditEvent event = AuditEventParser.parse(json);

        assertNotNull(event);
        assertEquals(AuditEvent.CATEGORY_RUNTIME, event.getCategory());
        assertEquals(AuditEvent.LEVEL_ERROR, event.getLevel());
        assertFalse(event.isSuccess());
        assertEquals("runtime-" + AuditEventParser.UNKNOWN, event.getModule());
        assertEquals(event.getModule(), event.getResourceId());
    }

    @Test
    void infersAuthCategoryFromAction() {
        String json = "{\"action\":\"LOGIN\",\"reason\":\"账号被拒绝\",\"tsMs\":" + TS + "}";

        AuditEvent event = AuditEventParser.parse(json);

        assertNotNull(event);
        assertEquals(AuditEvent.CATEGORY_AUTH, event.getCategory());
        assertFalse(event.isSuccess());
        assertEquals(AuditEvent.LEVEL_WARN, event.getLevel());
    }

    @Test
    void fillsMissingOptionalFields() {
        String json = "{\"action\":\"READ\",\"tsMs\":0}";

        AuditEvent event = AuditEventParser.parse(json);

        assertNotNull(event);
        assertNotNull(event.getEventId());
        assertTrue(event.getEventId().length() > 8);
        assertTrue(event.getTsMs() > 0L);
        assertNotNull(event.getAttributes());
        assertNotNull(event.getModule());
        assertNotNull(event.getResourceId());
        assertEquals(AuditEvent.CATEGORY_OPERATION, event.getCategory());
        assertEquals(AuditEvent.LEVEL_INFO, event.getLevel());
        assertTrue(event.isSuccess());
    }

    @Test
    void normalizesCategoryCaseAndLevel() {
        String json = "{\"category\":\"operation\",\"level\":\"warn\",\"action\":\"DELETE\","
                + "\"userId\":\"u9\",\"tsMs\":" + TS + "}";

        AuditEvent event = AuditEventParser.parse(json);

        assertNotNull(event);
        assertEquals(AuditEvent.CATEGORY_OPERATION, event.getCategory());
        assertEquals(AuditEvent.LEVEL_WARN, event.getLevel());
    }

    @Test
    void dropsMalformedJson() {
        assertNull(AuditEventParser.parse("{\"eventId\":", "drizzlepal.audit.operation"));
        assertNull(AuditEventParser.parse("not a json at all"));
        assertNull(AuditEventParser.parse("[1,2,3]"));
        assertNull(AuditEventParser.parse("123"));
    }

    @Test
    void dropsBlankPayload() {
        assertNull(AuditEventParser.parse(null));
        assertNull(AuditEventParser.parse("   "));
    }

    @Test
    void resolvesCategoryFromTopic() {
        assertEquals(AuditEvent.CATEGORY_OPERATION,
                AuditEventParser.categoryFromTopic("drizzlepal.audit.operation"));
        assertEquals(AuditEvent.CATEGORY_AUTH, AuditEventParser.categoryFromTopic("drizzlepal.audit.auth"));
        assertEquals(AuditEvent.CATEGORY_RUNTIME,
                AuditEventParser.categoryFromTopic("drizzlepal.audit.runtime"));
        assertEquals(AuditEvent.CATEGORY_RISK, AuditEventParser.categoryFromTopic("drizzlepal.risk.events"));
        assertNull(AuditEventParser.categoryFromTopic(null));
        assertNull(AuditEventParser.categoryFromTopic("drizzlepal.unknown"));
    }
}
