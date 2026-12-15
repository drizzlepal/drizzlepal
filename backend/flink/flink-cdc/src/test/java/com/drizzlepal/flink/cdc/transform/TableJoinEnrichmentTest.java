package com.drizzlepal.flink.cdc.transform;

import com.drizzlepal.flink.cdc.model.CdcRecord;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link TableJoinEnrichment} 的维表增强逻辑单元测试。
 */
class TableJoinEnrichmentTest {

    /** 测试用 JSON 解析器。 */
    private final ObjectMapper mapper = new ObjectMapper();

    /** 构造一条用户插入记录。 */
    private CdcRecord userRecord() {
        CdcRecord record = new CdcRecord();
        record.setDatabase("drizzlepal");
        record.setTable("user");
        record.setOperation(CdcRecord.OP_CREATE);
        record.setAfter("{\"id\":1,\"organization_id\":\"org-1\",\"name\":\"alice\"}");
        record.setSource("drizzlepal.auth.user");
        return record;
    }

    /** 构造组织维表。 */
    private TableJoinEnrichment.EnrichmentDimension organizationDimension() {
        Map<String, Map<String, String>> rows = new LinkedHashMap<>();
        Map<String, String> row = new LinkedHashMap<>();
        row.put("name", "研发中心");
        row.put("level", "1");
        rows.put("org-1", row);
        return new TableJoinEnrichment.EnrichmentDimension("organization", "organization_id", "org_", rows);
    }

    @Test
    @DisplayName("未配置维度时原样透传同一实例")
    void shouldPassThroughWithoutDimensions() {
        TableJoinEnrichment enrichment = TableJoinEnrichment.empty();
        CdcRecord record = userRecord();

        assertSame(record, enrichment.enrich(record));
        assertEquals(0, enrichment.dimensionCount());
    }

    @Test
    @DisplayName("命中文档维表时注入带前缀的维度字段")
    void shouldInjectDimensionFields() {
        TableJoinEnrichment enrichment = new TableJoinEnrichment(List.of(organizationDimension()));

        CdcRecord enriched = enrichment.enrich(userRecord());

        JsonNode after = readTree(enriched.getAfter());
        assertEquals("研发中心", after.get("org_name").asText());
        assertEquals("1", after.get("org_level").asText());
        assertEquals("alice", after.get("name").asText());
        assertEquals(1L, after.get("id").asLong());
    }

    @Test
    @DisplayName("维表未命中时保持原值不变")
    void shouldKeepRecordWhenDimensionMisses() {
        CdcRecord record = userRecord();
        record.setAfter("{\"id\":2,\"organization_id\":\"unknown\"}");
        TableJoinEnrichment enrichment = new TableJoinEnrichment(List.of(organizationDimension()));

        CdcRecord enriched = enrichment.enrich(record);

        assertEquals("{\"id\":2,\"organization_id\":\"unknown\"}", enriched.getAfter());
    }

    @Test
    @DisplayName("不覆盖事实表已有字段")
    void shouldNotOverwriteExistingFields() {
        CdcRecord record = userRecord();
        record.setAfter("{\"id\":1,\"organization_id\":\"org-1\",\"org_name\":\"原有值\"}");
        TableJoinEnrichment enrichment = new TableJoinEnrichment(List.of(organizationDimension()));

        JsonNode after = readTree(enrichment.enrich(record).getAfter());

        assertEquals("原有值", after.get("org_name").asText());
        assertEquals("1", after.get("org_level").asText());
    }

    @Test
    @DisplayName("删除记录（after 为空）与非法 JSON 直接透传")
    void shouldPassThroughDeleteAndInvalidJson() {
        TableJoinEnrichment enrichment = new TableJoinEnrichment(List.of(organizationDimension()));

        CdcRecord deleted = userRecord();
        deleted.setOperation(CdcRecord.OP_DELETE);
        deleted.setAfter(null);
        assertSame(deleted, enrichment.enrich(deleted));

        CdcRecord broken = userRecord();
        broken.setAfter("{broken");
        assertSame(broken, enrichment.enrich(broken));

        CdcRecord array = userRecord();
        array.setAfter("[1,2]");
        assertSame(array, enrichment.enrich(array));

        assertNull(enrichment.enrich(null));
    }

    @Test
    @DisplayName("按行数据构建维表并统计行数")
    void shouldBuildDimensionFromRows() {
        Map<String, String> row = new LinkedHashMap<>();
        row.put("org_id", "org-9");
        row.put("name", "门诊部");
        TableJoinEnrichment.EnrichmentDimension dimension =
                TableJoinEnrichment.EnrichmentDimension.of("organization", "organization_id", "org_id", "dim_",
                        List.of(row));

        assertEquals(1, dimension.size());
        assertEquals("organization", dimension.getName());
        assertEquals("organization_id", dimension.getKeyField());
        assertEquals("dim_", dimension.getPrefix());

        CdcRecord record = userRecord();
        record.setAfter("{\"id\":1,\"organization_id\":\"org-9\"}");
        JsonNode after = readTree(new TableJoinEnrichment(List.of(dimension)).enrich(record).getAfter());
        assertEquals("门诊部", after.get("dim_name").asText());
        assertFalse(after.has("dim_org_id"));
    }

    /** 解析 JSON 树。 */
    private JsonNode readTree(String json) {
        try {
            return mapper.readTree(json);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
