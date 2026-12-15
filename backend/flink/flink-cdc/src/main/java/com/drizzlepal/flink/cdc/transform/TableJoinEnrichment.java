package com.drizzlepal.flink.cdc.transform;

import com.drizzlepal.flink.cdc.config.CdcPipelineConfig;
import com.drizzlepal.flink.cdc.model.CdcRecord;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 维表关联增强算子。
 *
 * <p>
 * 用静态内存维表（用户 / 组织 / 科室 / 医生等）为变更记录补充维度字段，纯内存查表，不做任何外部 I/O、异步调用或阻塞操作，
 * 因此不会影响 CDC 主链路的处理延迟。核心逻辑收敛在纯方法 {@link #enrich(CdcRecord)} 中，便于单元测试。
 * </p>
 *
 * <p>
 * 未配置任何维度时算子原样透传记录（同一个实例），保证零开销。
 * </p>
 */
public class TableJoinEnrichment extends org.apache.flink.streaming.api.functions.ProcessFunction<CdcRecord, CdcRecord> {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 日志工具。 */
    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger(TableJoinEnrichment.class);

    /** JSON 解析器（线程安全）。 */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 维表定义列表。 */
    private final List<EnrichmentDimension> dimensions;

    /**
     * 使用维表定义构造增强算子。
     *
     * @param dimensions
     *        维表定义列表，可为 null
     */
    public TableJoinEnrichment(List<EnrichmentDimension> dimensions) {
        this.dimensions = dimensions == null ? List.of() : List.copyOf(dimensions);
    }

    /**
     * 构造不携带任何维度的透传算子。
     *
     * @return 透传实例
     */
    public static TableJoinEnrichment empty() {
        return new TableJoinEnrichment(List.of());
    }

    /**
     * 依据管道配置构造增强算子。
     *
     * <p>
     * 当前 {@link CdcPipelineConfig} 未包含维表定义（维表由上游作业以静态数据下发），因此本方法返回透传算子； 维度可通过
     * {@link #TableJoinEnrichment(List)} 注入。
     * </p>
     *
     * @param config
     *        管道配置
     * @return 增强算子
     */
    public static TableJoinEnrichment fromConfig(CdcPipelineConfig config) {
        LOG.info("维表关联初始化：配置中未声明维表定义，使用透传模式（enrichment disabled）");
        return empty();
    }

    /**
     * 初始化算子。
     *
     * @param parameters
     *        运行时参数
     */
    @Override
    public void open(org.apache.flink.configuration.Configuration parameters) {
        LOG.info("维表关联启动：dimensions={}", dimensions.size());
    }

    /**
     * 处理一条变更记录。
     *
     * @param record
     *        变更记录
     * @param ctx
     *        算子上下文
     * @param out
     *        下游收集器
     */
    @Override
    public void processElement(CdcRecord record,
            org.apache.flink.streaming.api.functions.ProcessFunction<CdcRecord, CdcRecord>.Context ctx,
            org.apache.flink.util.Collector<CdcRecord> out) {
        out.collect(enrich(record));
    }

    /**
     * 纯函数：按静态维表补充维度字段。
     *
     * @param record
     *        待增强的变更记录，可为 null
     * @return 增强后的记录；无可用维度或无需变更时返回入参实例本身
     */
    public CdcRecord enrich(CdcRecord record) {
        if (record == null || dimensions.isEmpty() || record.getAfter() == null) {
            return record;
        }
        JsonNode node;
        try {
            node = MAPPER.readTree(record.getAfter());
        } catch (IOException e) {
            LOG.warn("维表关联跳过：after 镜像不是合法 JSON，table={}", record.getTable());
            return record;
        }
        if (node == null || !node.isObject()) {
            return record;
        }
        ObjectNode object = (ObjectNode) node;
        boolean changed = false;
        for (EnrichmentDimension dimension : dimensions) {
            changed |= dimension.apply(object, record);
        }
        if (!changed) {
            return record;
        }
        record.setAfter(object.toString());
        return record;
    }

    /** 输出维表定义数量，便于测试与日志。 */
    public int dimensionCount() {
        return dimensions.size();
    }

    /**
     * 维表定义：把维表某一行的列值以固定前缀注入事实表记录。
     */
    public static final class EnrichmentDimension {

        /** 维度名称，仅用于日志与调试。 */
        private final String name;

        /** 关联键在事实表 JSON 中的字段名。 */
        private final String keyField;

        /** 注入字段的前缀，避免与事实表字段冲突。 */
        private final String prefix;

        /** 维表数据：关联键 → (列名 → 列值)。 */
        private final Map<String, Map<String, String>> rows;

        /**
         * 构造维表定义。
         *
         * @param name
         *        维度名称
         * @param keyField
         *        关联键字段名
         * @param prefix
         *        注入字段前缀
         * @param rows
         *        维表数据（关联键 → 列值）
         */
        public EnrichmentDimension(String name, String keyField, String prefix, Map<String, Map<String, String>> rows) {
            this.name = name;
            this.keyField = keyField;
            this.prefix = prefix == null ? "" : prefix;
            this.rows = rows == null ? Collections.emptyMap() : new LinkedHashMap<>(rows);
        }

        /**
         * 便捷构造：以列表形式的行数据建立维表。
         *
         * <p>
         * 关联键列本身不参与注入（它已存在于事实表），只注入其余列。
         * </p>
         *
         * @param name
         *        维度名称
         * @param keyField
         *        关联键字段名
         * @param keyColumn
         *        维表键列名（与 keyField 取值对应）
         * @param prefix
         *        注入字段前缀
         * @param rows
         *        维表行（列名 → 列值）
         * @return 维表定义
         */
        public static EnrichmentDimension of(String name, String keyField, String keyColumn, String prefix,
                List<Map<String, String>> rows) {
            Map<String, Map<String, String>> indexed = new LinkedHashMap<>();
            for (Map<String, String> row : rows) {
                String key = row.get(keyColumn);
                if (key != null) {
                    Map<String, String> attributes = new LinkedHashMap<>(row);
                    attributes.remove(keyColumn);
                    indexed.put(key, attributes);
                }
            }
            return new EnrichmentDimension(name, keyField, prefix, indexed);
        }

        /** 把命中的维度列写入记录 JSON，返回是否发生写入。 */
        boolean apply(ObjectNode object, CdcRecord record) {
            JsonNode keyNode = object.get(keyField);
            if (keyNode == null || keyNode.isNull()) {
                return false;
            }
            Map<String, String> row = rows.get(keyNode.asText());
            if (row == null) {
                return false;
            }
            boolean changed = false;
            for (Map.Entry<String, String> column : row.entrySet()) {
                String field = prefix + column.getKey();
                if (object.has(field) || column.getValue() == null) {
                    continue;
                }
                object.put(field, column.getValue());
                changed = true;
            }
            LOG.debug("维表关联命中：dimension={}, table={}, key={}", name, record.getTable(), keyNode.asText());
            return changed;
        }

        /** 获取维度名称。 */
        public String getName() {
            return name;
        }

        /** 获取关联键字段名。 */
        public String getKeyField() {
            return keyField;
        }

        /** 获取注入字段前缀。 */
        public String getPrefix() {
            return prefix;
        }

        /** 获取维表行数。 */
        public int size() {
            return rows.size();
        }
    }

    /** 便捷方法：构造维表定义列表。 */
    public static List<EnrichmentDimension> dimensions(EnrichmentDimension... items) {
        List<EnrichmentDimension> list = new ArrayList<>();
        Collections.addAll(list, items);
        return list;
    }
}
