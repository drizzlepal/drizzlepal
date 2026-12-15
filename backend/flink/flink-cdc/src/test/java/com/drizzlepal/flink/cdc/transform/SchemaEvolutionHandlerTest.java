package com.drizzlepal.flink.cdc.transform;

import com.drizzlepal.flink.cdc.model.CdcRecord;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link SchemaEvolutionHandler} 的 JSON 映射单元测试。
 */
class SchemaEvolutionHandlerTest {

    /** 测试用 JSON 解析器。 */
    private final ObjectMapper mapper = new ObjectMapper();

    /** 构造带 schema 包装的 DEBEZIUM 消息。 */
    private String wrapped(String payload) {
        return "{\"schema\":{\"type\":\"struct\"},\"payload\":" + payload + "}";
    }

    @Test
    @DisplayName("插入事件：映射库表、操作类型、时间戳与来源")
    void shouldMapInsertEvent() throws Exception {
        String json = wrapped("{\"before\":null,\"after\":{\"id\":1,\"name\":\"alice\"},"
                + "\"source\":{\"db\":\"drizzlepal\",\"schema\":\"auth\",\"table\":\"user\"},"
                + "\"op\":\"c\",\"ts_ms\":1710000000000}");

        SchemaEvolutionHandler.ParsedEvent event = SchemaEvolutionHandler.parse(json);

        assertEquals(SchemaEvolutionHandler.EventKind.DATA, event.getKind());
        CdcRecord record = event.getRecord();
        assertEquals("drizzlepal", record.getDatabase());
        assertEquals("user", record.getTable());
        assertEquals(CdcRecord.OP_CREATE, record.getOperation());
        assertEquals("drizzlepal.auth.user", record.getSource());
        assertEquals(1710000000000L, record.getTsMs());
        assertEquals(SchemaEvolutionHandler.INITIAL_SCHEMA_VERSION, record.getSchemaVersion());
        assertNull(record.getBefore());
        JsonNode after = mapper.readTree(record.getAfter());
        assertEquals(1L, after.get("id").asLong());
        assertEquals("alice", after.get("name").asText());
    }

    @Test
    @DisplayName("更新事件：before/after 双镜像都保留")
    void shouldMapUpdateEvent() throws Exception {
        String json = wrapped("{\"before\":{\"id\":7,\"name\":\"old\"},\"after\":{\"id\":7,\"name\":\"new\"},"
                + "\"source\":{\"db\":\"drizzlepal\",\"schema\":\"auth\",\"table\":\"user\"},"
                + "\"op\":\"u\",\"ts_ms\":1710000001000}");

        CdcRecord record = SchemaEvolutionHandler.parse(json, 3).getRecord();

        assertEquals(CdcRecord.OP_UPDATE, record.getOperation());
        assertEquals(3, record.getSchemaVersion());
        assertEquals("old", mapper.readTree(record.getBefore()).get("name").asText());
        assertEquals("new", mapper.readTree(record.getAfter()).get("name").asText());
    }

    @Test
    @DisplayName("删除事件：after 为空，标记为删除")
    void shouldMapDeleteEvent() {
        String json = wrapped("{\"before\":{\"id\":9},\"after\":null,"
                + "\"source\":{\"db\":\"drizzlepal\",\"schema\":\"tag\",\"table\":\"tag\"},"
                + "\"op\":\"d\",\"ts_ms\":1710000002000}");

        CdcRecord record = SchemaEvolutionHandler.parse(json).getRecord();

        assertEquals(CdcRecord.OP_DELETE, record.getOperation());
        assertTrue(record.isDelete());
        assertNull(record.getAfter());
        assertEquals("{\"id\":9}", record.getBefore());
    }

    @Test
    @DisplayName("快照读取事件按数据事件处理")
    void shouldMapSnapshotReadEvent() {
        String json = wrapped("{\"after\":{\"id\":2},"
                + "\"source\":{\"db\":\"drizzlepal\",\"schema\":\"content\",\"table\":\"content\"},"
                + "\"op\":\"r\",\"ts_ms\":1710000003000}");

        CdcRecord record = SchemaEvolutionHandler.parse(json).getRecord();

        assertEquals(CdcRecord.OP_READ, record.getOperation());
        assertEquals("content", record.getTable());
    }

    @Test
    @DisplayName("Postgres historyRecord 形式的 DDL 事件不向下游发射")
    void shouldDropHistoryRecordSchemaChange() {
        String json = wrapped("{\"source\":{\"db\":\"drizzlepal\"},"
                + "\"historyRecord\":\"{\\\"ddl\\\":\\\"ALTER TABLE auth.user ADD COLUMN age int\\\"}\"}");

        SchemaEvolutionHandler.ParsedEvent event = SchemaEvolutionHandler.parse(json);

        assertEquals(SchemaEvolutionHandler.EventKind.SCHEMA_CHANGE, event.getKind());
        assertNull(event.getRecord());
        assertTrue(event.getDetail().contains("ALTER TABLE"));
    }

    @Test
    @DisplayName("带 ddl 字段的表结构变更事件被识别并解析表名")
    void shouldDetectDdlEventWithTableName() {
        String json = wrapped("{\"ddl\":\"DROP TABLE tag.tag\",\"table\":\"tag\"}");

        SchemaEvolutionHandler.ParsedEvent event = SchemaEvolutionHandler.parse(json);

        assertEquals(SchemaEvolutionHandler.EventKind.SCHEMA_CHANGE, event.getKind());
        assertEquals("tag", event.getTable());
    }

    @Test
    @DisplayName("非数据操作的 op（truncate 等）按结构变更事件处理")
    void shouldTreatUnknownOperationAsSchemaChange() {
        String json = wrapped("{\"after\":null,"
                + "\"source\":{\"db\":\"drizzlepal\",\"schema\":\"tag\",\"table\":\"tag\"},\"op\":\"t\"}");

        SchemaEvolutionHandler.ParsedEvent event = SchemaEvolutionHandler.parse(json);

        assertEquals(SchemaEvolutionHandler.EventKind.SCHEMA_CHANGE, event.getKind());
        assertEquals("tag", event.getTable());
    }

    @Test
    @DisplayName("非法/无法识别的 JSON 被丢弃")
    void shouldDropInvalidMessages() {
        assertEquals(SchemaEvolutionHandler.EventKind.INVALID, SchemaEvolutionHandler.parse(null).getKind());
        assertEquals(SchemaEvolutionHandler.EventKind.INVALID, SchemaEvolutionHandler.parse("  ").getKind());
        assertEquals(SchemaEvolutionHandler.EventKind.INVALID, SchemaEvolutionHandler.parse("{not json").getKind());
        assertEquals(SchemaEvolutionHandler.EventKind.INVALID, SchemaEvolutionHandler.parse("[]").getKind());
        assertEquals(SchemaEvolutionHandler.EventKind.INVALID,
                SchemaEvolutionHandler.parse("{\"payload\":null}").getKind());
        assertEquals(SchemaEvolutionHandler.EventKind.INVALID,
                SchemaEvolutionHandler.parse("{\"payload\":{\"after\":{}}}").getKind());
        assertNull(SchemaEvolutionHandler.parse("{not json").getRecord());
    }

    @Test
    @DisplayName("json/jsonb 嵌套对象与数组原样保留")
    void shouldPreserveJsonJsonbAndArrayValues() throws Exception {
        String json = wrapped("{\"after\":{\"id\":3,"
                + "\"profile\":{\"city\":\"上海\",\"tags\":[\"a\",\"b\"]},"
                + "\"jsonb_col\":{\"nested\":{\"k\":1}},\"array_col\":[1,2,3],\"null_col\":null},"
                + "\"source\":{\"db\":\"drizzlepal\",\"schema\":\"auth\",\"table\":\"user\"},"
                + "\"op\":\"c\",\"ts_ms\":1710000004000}");

        JsonNode after = mapper.readTree(SchemaEvolutionHandler.parse(json).getRecord().getAfter());

        assertTrue(after.get("profile").isObject());
        assertEquals("上海", after.get("profile").get("city").asText());
        assertTrue(after.get("profile").get("tags").isArray());
        assertEquals("b", after.get("profile").get("tags").get(1).asText());
        assertTrue(after.get("jsonb_col").get("nested").isObject());
        assertEquals(1, after.get("jsonb_col").get("nested").get("k").asInt());
        assertTrue(after.get("array_col").isArray());
        assertEquals(3, after.get("array_col").get(2).asInt());
        assertTrue(after.has("null_col"));
        assertTrue(after.get("null_col").isNull());
    }

    @Test
    @DisplayName("缺少 schema 包装的消息同样可以直接解析")
    void shouldParseUnwrappedPayload() {
        String json = "{\"after\":{\"id\":4},"
                + "\"source\":{\"db\":\"drizzlepal\",\"schema\":\"tool\",\"table\":\"tool\"},\"op\":\"c\"}";

        CdcRecord record = SchemaEvolutionHandler.parse(json).getRecord();

        assertEquals("tool", record.getTable());
        assertEquals("drizzlepal.tool.tool", record.getSource());
        assertEquals(0L, record.getTsMs());
    }

    @Test
    @DisplayName("JSON 文本转换：null 节点返回 null")
    void shouldConvertJsonText() {
        assertNull(SchemaEvolutionHandler.toJsonText(null));
        assertNull(SchemaEvolutionHandler.toJsonText(mapper.nullNode()));
        assertEquals("{\"a\":1}", SchemaEvolutionHandler.toJsonText(mapper.createObjectNode().put("a", 1)));
    }
}
