package com.drizzlepal.flink.cdc.transform;

import com.drizzlepal.flink.cdc.model.CdcRecord;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Schema 演进处理器。
 *
 * <p>
 * 把 Flink CDC（Debezium）输出的 JSON 字符串解析为统一的 {@link CdcRecord}：数据变更（c/r/u/d）向下游发射， DDL /
 * 表结构变更事件只更新本地表结构版本缓存并记录日志，非法或无法识别的消息记录告警后丢弃。
 * </p>
 *
 * <p>
 * JSON→CdcRecord 的映射逻辑收敛在纯静态方法 {@link #parse(String)} 中，便于脱离 Flink 运行时的单元测试。
 * </p>
 */
public class SchemaEvolutionHandler extends org.apache.flink.streaming.api.functions.ProcessFunction<String, CdcRecord> {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 日志工具。 */
    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger(SchemaEvolutionHandler.class);

    /** JSON 解析器（线程安全）。 */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 表结构版本号初始值。 */
    public static final int INITIAL_SCHEMA_VERSION = 1;

    /** Debezium 事件包装节点名。 */
    private static final String FIELD_PAYLOAD = "payload";

    /** 操作类型字段名。 */
    private static final String FIELD_OP = "op";

    /** 变更前镜像字段名。 */
    private static final String FIELD_BEFORE = "before";

    /** 变更后镜像字段名。 */
    private static final String FIELD_AFTER = "after";

    /** 来源节点字段名。 */
    private static final String FIELD_SOURCE = "source";

    /** 时间戳字段名。 */
    private static final String FIELD_TS_MS = "ts_ms";

    /** 来源数据库字段名。 */
    private static final String FIELD_DB = "db";

    /** 来源模式字段名。 */
    private static final String FIELD_SCHEMA = "schema";

    /** 来源表名字段名。 */
    private static final String FIELD_TABLE = "table";

    /** DDL 语句字段名。 */
    private static final String FIELD_DDL = "ddl";

    /** 表结构变更节点字段名。 */
    private static final String FIELD_SCHEMA_CHANGE = "schemaChange";

    /** 表结构变更集合字段名。 */
    private static final String FIELD_TABLE_CHANGES = "tableChanges";

    /** 表结构变更历史记录字段名（Postgres incremental source 的 DDL 事件载体）。 */
    private static final String FIELD_HISTORY_RECORD = "historyRecord";

    /** 无法确定表名时使用的全局表结构版本键。 */
    private static final String GLOBAL_SCHEMA_KEY = "*";

    /** 日志中保留的最大消息长度。 */
    private static final int LOG_ABBREVIATE_LENGTH = 256;

    /** 表名 → 当前表结构版本号。 */
    private transient Map<String, Integer> schemaVersions;

    /**
     * 初始化表结构版本缓存。
     *
     * @param parameters
     *        运行时参数
     */
    @Override
    public void open(org.apache.flink.configuration.Configuration parameters) {
        schemaVersions = new HashMap<>(16);
    }

    /**
     * 处理一条 Debezium JSON 消息。
     *
     * @param value
     *        原始 JSON 文本
     * @param ctx
     *        算子上下文
     * @param out
     *        下游收集器
     */
    @Override
    public void processElement(String value,
            org.apache.flink.streaming.api.functions.ProcessFunction<String, CdcRecord>.Context ctx,
            org.apache.flink.util.Collector<CdcRecord> out) {
        ParsedEvent event = parse(value);
        switch (event.getKind()) {
            case DATA:
                CdcRecord record = event.getRecord();
                int version = versions().getOrDefault(record.getTable(),
                        versions().getOrDefault(GLOBAL_SCHEMA_KEY, INITIAL_SCHEMA_VERSION));
                record.setSchemaVersion(version);
                out.collect(record);
                break;
            case SCHEMA_CHANGE:
                bumpSchemaVersion(event.getTable());
                LOG.info("捕获表结构变更事件（仅更新缓存，不向下游发射）：table={}, detail={}",
                        event.getTable(), event.getDetail());
                break;
            default:
                LOG.warn("丢弃无法识别的 CDC 消息：detail={}, message={}",
                        event.getDetail(), abbreviate(value));
                break;
        }
    }

    /**
     * 解析 Debezium JSON，返回事件类型与映射结果。
     *
     * @param json
     *        原始 JSON 文本
     * @return 解析结果，永不返回 null
     */
    public static ParsedEvent parse(String json) {
        return parse(json, INITIAL_SCHEMA_VERSION);
    }

    /**
     * 解析 Debezium JSON，返回事件类型与映射结果。
     *
     * @param json
     *        原始 JSON 文本
     * @param schemaVersion
     *        应用在数据事件上的表结构版本号
     * @return 解析结果，永不返回 null
     */
    public static ParsedEvent parse(String json, int schemaVersion) {
        if (json == null || json.isBlank()) {
            return ParsedEvent.invalid("空消息");
        }
        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (IOException e) {
            return ParsedEvent.invalid("JSON 解析失败: " + e.getMessage());
        }
        if (root == null || root.isNull() || !root.isObject()) {
            return ParsedEvent.invalid("消息不是 JSON 对象");
        }
        JsonNode payload = root.has(FIELD_PAYLOAD) ? root.get(FIELD_PAYLOAD) : root;
        if (payload == null || payload.isNull() || !payload.isObject()) {
            return ParsedEvent.invalid("payload 节点缺失");
        }
        if (isSchemaChange(payload)) {
            return ParsedEvent.schemaChange(resolveTable(payload), describeSchemaChange(payload));
        }
        String op = text(payload, FIELD_OP);
        if (op == null || op.isEmpty()) {
            return ParsedEvent.invalid("缺少 op 字段");
        }
        if (!isDataOperation(op)) {
            return ParsedEvent.schemaChange(resolveTable(payload), "op=" + op);
        }
        return ParsedEvent.data(mapDataEvent(payload, op, schemaVersion), resolveTable(payload), "op=" + op);
    }

    /**
     * 把数据变更 payload 映射为 CDC 记录。
     *
     * @param payload
     *        Debezium payload 节点
     * @param op
     *        操作类型
     * @param schemaVersion
     *        表结构版本号
     * @return 归一化后的 CDC 记录
     */
    public static CdcRecord mapDataEvent(JsonNode payload, String op, int schemaVersion) {
        JsonNode source = payload.path(FIELD_SOURCE);
        CdcRecord record = new CdcRecord();
        record.setDatabase(text(source, FIELD_DB));
        record.setTable(text(source, FIELD_TABLE));
        record.setOperation(op);
        record.setBefore(toJsonText(payload.get(FIELD_BEFORE)));
        record.setAfter(toJsonText(payload.get(FIELD_AFTER)));
        record.setSource(buildSource(source));
        record.setTsMs(payload.path(FIELD_TS_MS).asLong(0L));
        record.setSchemaVersion(schemaVersion);
        return record;
    }

    /**
     * 把 JSON 节点转为原始 JSON 文本，保留 json/jsonb 嵌套结构与数组顺序。
     *
     * @param node
     *        JSON 节点，可为 null
     * @return JSON 文本；节点为 null 或 NullNode 时返回 null
     */
    public static String toJsonText(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(node);
        } catch (IOException e) {
            throw new IllegalStateException("序列化 JSON 节点失败", e);
        }
    }

    /** 惰性初始化表结构版本缓存。 */
    private Map<String, Integer> versions() {
        if (schemaVersions == null) {
            schemaVersions = new HashMap<>(16);
        }
        return schemaVersions;
    }

    /**
     * 递增指定表的表结构版本号。
     *
     * <p>
     * Postgres 的 DDL 事件以 historyRecord 形式下发，不一定携带表名；无法定位表时递增全局版本键， 数据事件按“表版本优先、全局版本兜底”的规则取值。
     * </p>
     */
    private void bumpSchemaVersion(String table) {
        versions().merge(table == null ? GLOBAL_SCHEMA_KEY : table, 1, Integer::sum);
    }

    /** 是否为数据变更操作。 */
    private static boolean isDataOperation(String op) {
        return CdcRecord.OP_CREATE.equals(op) || CdcRecord.OP_READ.equals(op)
                || CdcRecord.OP_UPDATE.equals(op) || CdcRecord.OP_DELETE.equals(op);
    }

    /** 是否为 DDL / 表结构变更事件。 */
    private static boolean isSchemaChange(JsonNode payload) {
        return payload.has(FIELD_DDL) || payload.has(FIELD_SCHEMA_CHANGE)
                || payload.has(FIELD_TABLE_CHANGES) || payload.has(FIELD_HISTORY_RECORD);
    }

    /** 描述 DDL 事件内容，供日志输出。 */
    private static String describeSchemaChange(JsonNode payload) {
        String ddl = text(payload, FIELD_DDL);
        if (ddl != null) {
            return "ddl=" + ddl;
        }
        if (payload.has(FIELD_TABLE_CHANGES)) {
            return "tableChanges=" + payload.get(FIELD_TABLE_CHANGES).size();
        }
        String history = text(payload, FIELD_HISTORY_RECORD);
        if (history != null) {
            return "historyRecord=" + abbreviate(history);
        }
        return "schema-change";
    }

    /** 解析表名：优先 source.table，其次顶层 table 字段。 */
    private static String resolveTable(JsonNode payload) {
        JsonNode source = payload.path(FIELD_SOURCE);
        String table = text(source, FIELD_TABLE);
        if (table == null) {
            table = text(payload, FIELD_TABLE);
        }
        return table;
    }

    /** 拼接来源标识。 */
    private static String buildSource(JsonNode source) {
        String database = text(source, FIELD_DB);
        String schema = text(source, FIELD_SCHEMA);
        String table = text(source, FIELD_TABLE);
        StringBuilder builder = new StringBuilder();
        if (database != null) {
            builder.append(database);
        }
        if (schema != null) {
            builder.append(builder.length() > 0 ? "." : "").append(schema);
        }
        if (table != null) {
            builder.append(builder.length() > 0 ? "." : "").append(table);
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    /** 读取文本字段，缺失或 NullNode 返回 null。 */
    private static String text(JsonNode node, String field) {
        if (node == null || !node.isObject()) {
            return null;
        }
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        return value.asText();
    }

    /** 截断日志中的超长消息。 */
    private static String abbreviate(String value) {
        if (value == null) {
            return "null";
        }
        return value.length() <= LOG_ABBREVIATE_LENGTH ? value : value.substring(0, LOG_ABBREVIATE_LENGTH) + "...";
    }

    /**
     * 事件类型。
     */
    public enum EventKind {

        /** 数据变更事件，需要向下游发射。 */
        DATA,

        /** 表结构 / DDL 事件，只更新缓存并记录日志。 */
        SCHEMA_CHANGE,

        /** 无法识别的消息，丢弃。 */
        INVALID
    }

    /**
     * 解析结果。
     */
    public static final class ParsedEvent {

        /** 事件类型。 */
        private final EventKind kind;

        /** 数据记录，仅 DATA 事件非空。 */
        private final CdcRecord record;

        /** 涉及的表名，可能为 null。 */
        private final String table;

        /** 解析说明，用于日志。 */
        private final String detail;

        /** 构造解析结果。 */
        private ParsedEvent(EventKind kind, CdcRecord record, String table, String detail) {
            this.kind = kind;
            this.record = record;
            this.table = table;
            this.detail = detail;
        }

        /** 构造数据事件结果。 */
        static ParsedEvent data(CdcRecord record, String table, String detail) {
            return new ParsedEvent(EventKind.DATA, record, table, detail);
        }

        /** 构造表结构变更事件结果。 */
        static ParsedEvent schemaChange(String table, String detail) {
            return new ParsedEvent(EventKind.SCHEMA_CHANGE, null, table, detail);
        }

        /** 构造非法消息结果。 */
        static ParsedEvent invalid(String detail) {
            return new ParsedEvent(EventKind.INVALID, null, null, detail);
        }

        /** 获取事件类型。 */
        public EventKind getKind() {
            return kind;
        }

        /** 获取数据记录。 */
        public CdcRecord getRecord() {
            return record;
        }

        /** 获取涉及的表名。 */
        public String getTable() {
            return table;
        }

        /** 获取解析说明。 */
        public String getDetail() {
            return detail;
        }
    }
}
