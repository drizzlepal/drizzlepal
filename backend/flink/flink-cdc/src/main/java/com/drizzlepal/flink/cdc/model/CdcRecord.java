package com.drizzlepal.flink.cdc.model;

/**
 * CDC 变更记录。
 *
 * <p>
 * 由 Debezium 原始 JSON 归一化而来，是管道内部（transform/sink）统一流转的事件模型。 before/after 保持原始 JSON 文本，
 * 以便 Sink 端按列名动态生成 SQL，同时保留 json/jsonb/数组等复杂类型的原始结构。
 * </p>
 */
public class CdcRecord implements java.io.Serializable {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 插入操作。 */
    public static final String OP_CREATE = "c";

    /** 快照读取操作。 */
    public static final String OP_READ = "r";

    /** 更新操作。 */
    public static final String OP_UPDATE = "u";

    /** 删除操作。 */
    public static final String OP_DELETE = "d";

    /** 数据库名。 */
    private String database;

    /** 表名（不含 schema）。 */
    private String table;

    /** 操作类型：c/r/u/d。 */
    private String operation;

    /** 变更前镜像（JSON 文本，插入时为 null）。 */
    private String before;

    /** 变更后镜像（JSON 文本，删除时为 null）。 */
    private String after;

    /** 来源标识，来自 Debezium source 节点。 */
    private String source;

    /** 变更时间戳（毫秒）。 */
    private long tsMs;

    /** 表结构版本号，每发生一次 DDL 递增。 */
    private int schemaVersion;

    /**
     * 构造空记录（Flink POJO 与 Jackson 反序列化要求）。
     */
    public CdcRecord() {
    }

    /** 获取数据库名。 */
    public String getDatabase() {
        return database;
    }

    /** 设置数据库名。 */
    public void setDatabase(String database) {
        this.database = database;
    }

    /** 获取表名。 */
    public String getTable() {
        return table;
    }

    /** 设置表名。 */
    public void setTable(String table) {
        this.table = table;
    }

    /** 获取操作类型。 */
    public String getOperation() {
        return operation;
    }

    /** 设置操作类型。 */
    public void setOperation(String operation) {
        this.operation = operation;
    }

    /** 获取变更前镜像。 */
    public String getBefore() {
        return before;
    }

    /** 设置变更前镜像。 */
    public void setBefore(String before) {
        this.before = before;
    }

    /** 获取变更后镜像。 */
    public String getAfter() {
        return after;
    }

    /** 设置变更后镜像。 */
    public void setAfter(String after) {
        this.after = after;
    }

    /** 获取来源标识。 */
    public String getSource() {
        return source;
    }

    /** 设置来源标识。 */
    public void setSource(String source) {
        this.source = source;
    }

    /** 获取变更时间戳（毫秒）。 */
    public long getTsMs() {
        return tsMs;
    }

    /** 设置变更时间戳（毫秒）。 */
    public void setTsMs(long tsMs) {
        this.tsMs = tsMs;
    }

    /** 获取表结构版本号。 */
    public int getSchemaVersion() {
        return schemaVersion;
    }

    /** 设置表结构版本号。 */
    public void setSchemaVersion(int schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    /** 是否删除事件。 */
    public boolean isDelete() {
        return OP_DELETE.equals(operation);
    }

    /**
     * 输出可读的调试字符串。
     *
     * @return 记录摘要
     */
    @Override
    public String toString() {
        return "CdcRecord{database=" + database + ", table=" + table + ", operation=" + operation
                + ", tsMs=" + tsMs + ", schemaVersion=" + schemaVersion + "}";
    }
}
