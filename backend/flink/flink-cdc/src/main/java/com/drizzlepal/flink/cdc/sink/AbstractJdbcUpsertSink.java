package com.drizzlepal.flink.cdc.sink;

import com.drizzlepal.flink.cdc.model.CdcRecord;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * JDBC 批量写入算子基类。
 *
 * <p>
 * 按记录的表名与 after/before JSON 字段名动态构建 SQL：插入 / UPSERT 走批量执行，删除按主键（缺省时退化为 before 全字段匹配） 逐条执行。
 * 构建阶段不建立任何连接，连接只在 {@link #open(org.apache.flink.configuration.Configuration)} 中创建，符合 Flink 算子的生命周期约定。
 * </p>
 *
 * <p>
 * JDBC 驱动由运行环境提供（Flink lib/ 或 --classpath），本模块不打包数据库驱动。
 * </p>
 */
public abstract class AbstractJdbcUpsertSink extends
        org.apache.flink.streaming.api.functions.sink.RichSinkFunction<CdcRecord> {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 日志工具。 */
    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger(AbstractJdbcUpsertSink.class);

    /** JSON 解析器（线程安全）。 */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 删除条件优先使用的单列主键名。 */
    public static final String DEFAULT_KEY_COLUMN = "id";

    /** JDBC 连接地址。 */
    protected final String jdbcUrl;

    /** 数据库用户名。 */
    protected final String username;

    /** 数据库密码。 */
    protected final String password;

    /** 单批最大记录数。 */
    protected final int batchSize;

    /** 批次刷写间隔（毫秒），按事件驱动检查。 */
    protected final long flushIntervalMs;

    /** 数据库连接。 */
    private transient Connection connection;

    /** 按 SQL 分组的待写入批次。 */
    private transient Map<String, TableBuffer> buffers;

    /**
     * 构造 JDBC 写入算子。
     *
     * @param jdbcUrl
     *        JDBC 连接地址
     * @param username
     *        数据库用户名
     * @param password
     *        数据库密码
     * @param batchSize
     *        单批最大记录数
     * @param flushIntervalMs
     *        批次刷写间隔（毫秒）
     */
    protected AbstractJdbcUpsertSink(String jdbcUrl, String username, String password, int batchSize,
            long flushIntervalMs) {
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
        this.batchSize = Math.max(1, batchSize);
        this.flushIntervalMs = Math.max(0L, flushIntervalMs);
    }

    /**
     * 构建插入 / UPSERT 语句。
     *
     * @param qualifiedTable
     *        已加引号的表名
     * @param columns
     *        已加引号的列名列表
     * @return 完整 SQL
     */
    protected abstract String buildInsertSql(String qualifiedTable, List<String> columns);

    /**
     * 构建删除语句。
     *
     * @param qualifiedTable
     *        已加引号的表名
     * @param columns
     *        已加引号的删除条件列
     * @return 完整 SQL；返回 null 表示该目标库不支持删除
     */
    protected abstract String buildDeleteSql(String qualifiedTable, List<String> columns);

    /**
     * 为标识符加引号。
     *
     * @param identifier
     *        原始标识符
     * @return 加引号后的标识符
     */
    protected abstract String quote(String identifier);

    /**
     * 打开连接。
     *
     * @param parameters
     *        运行时参数
     * @throws Exception
     *         连接失败
     */
    @Override
    public void open(org.apache.flink.configuration.Configuration parameters) throws Exception {
        super.open(parameters);
        connection = DriverManager.getConnection(jdbcUrl, username, password);
        connection.setAutoCommit(false);
        buffers = new HashMap<>(16);
        LOG.info("JDBC Sink 已连接：target={}, batchSize={}, flushIntervalMs={}", jdbcUrl, batchSize, flushIntervalMs);
    }

    /**
     * 写入一条变更记录。
     *
     * @param record
     *        变更记录
     * @param context
     *        写入上下文
     * @throws Exception
     *         写入失败
     */
    @Override
    public void invoke(CdcRecord record, Context context) throws Exception {
        if (record == null) {
            return;
        }
        flushIfDue();
        if (record.isDelete()) {
            delete(record);
        } else {
            upsert(record);
        }
    }

    /**
     * 算子结束时刷写剩余批次。
     *
     * @throws Exception
     *         刷写失败
     */
    @Override
    public void finish() throws Exception {
        flushAll();
        super.finish();
    }

    /**
     * 关闭连接并释放资源。
     *
     * @throws Exception
     *         关闭失败
     */
    @Override
    public void close() throws Exception {
        try {
            flushAll();
        } finally {
            if (connection != null) {
                connection.close();
                connection = null;
            }
            super.close();
        }
    }

    /**
     * 把 JSON 节点转换为 JDBC 绑定值：json/jsonb 对象与数组保留为 JSON 文本，保持原始结构。
     *
     * @param node
     *        JSON 节点
     * @return JDBC 绑定值
     */
    public static Object toJdbcValue(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (node.isBoolean()) {
            return node.booleanValue();
        }
        if (node.isIntegralNumber()) {
            return node.longValue();
        }
        if (node.isFloatingPointNumber()) {
            return node.decimalValue();
        }
        if (node.isBigDecimal()) {
            return node.decimalValue();
        }
        if (node.isTextual()) {
            return node.textValue();
        }
        return node.toString();
    }

    /**
     * 提取 JSON 对象的字段名，保持原始顺序。
     *
     * @param node
     *        JSON 节点
     * @return 字段名列表
     */
    public static List<String> fieldNames(JsonNode node) {
        List<String> names = new ArrayList<>();
        if (node == null || !node.isObject()) {
            return names;
        }
        Iterator<String> iterator = node.fieldNames();
        while (iterator.hasNext()) {
            names.add(iterator.next());
        }
        return names;
    }

    /**
     * 解析 JSON 文本为对象节点。
     *
     * @param json
     *        JSON 文本
     * @return 对象节点；非法 JSON 或非对象返回 null
     */
    public static ObjectNode parseObject(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            JsonNode node = MAPPER.readTree(json);
            return node instanceof ObjectNode ? (ObjectNode) node : null;
        } catch (IOException e) {
            LOG.warn("Sink 跳过非法 JSON 记录：{}", e.getMessage());
            return null;
        }
    }

    /**
     * 构造写入语句（供测试与日志复用）。
     *
     * @param record
     *        变更记录
     * @param node
     *        after JSON 对象
     * @return 表名 + 列名 + SQL 的构建结果
     */
    public PreparedStatementHolder prepareInsert(CdcRecord record, ObjectNode node) {
        List<String> rawColumns = fieldNames(node);
        if (rawColumns.isEmpty()) {
            return null;
        }
        String table = quote(record.getTable());
        List<String> columns = new ArrayList<>(rawColumns.size());
        for (String column : rawColumns) {
            columns.add(quote(column));
        }
        return new PreparedStatementHolder(table, rawColumns, columns, buildInsertSql(table, columns));
    }

    /** 插入或更新一行。 */
    private void upsert(CdcRecord record) throws SQLException {
        ObjectNode node = parseObject(record.getAfter());
        if (node == null) {
            LOG.warn("Sink 跳过无 after 镜像的记录：table={}, op={}", record.getTable(), record.getOperation());
            return;
        }
        PreparedStatementHolder holder = prepareInsert(record, node);
        if (holder == null) {
            LOG.warn("Sink 跳过空记录：table={}, op={}", record.getTable(), record.getOperation());
            return;
        }
        TableBuffer buffer = bufferOf(holder);
        List<Object> row = new ArrayList<>(holder.getColumns().size());
        for (String column : holder.getRawColumns()) {
            row.add(toJdbcValue(node.get(column)));
        }
        buffer.add(row.toArray());
        if (buffer.pending() >= batchSize) {
            flush(buffer);
        }
    }

    /** 删除一行。 */
    private void delete(CdcRecord record) throws SQLException {
        ObjectNode node = parseObject(record.getBefore());
        if (node == null) {
            LOG.warn("Sink 跳过无 before 镜像的删除记录：table={}", record.getTable());
            return;
        }
        List<String> rawColumns = deleteColumns(node);
        List<String> columns = new ArrayList<>(rawColumns.size());
        for (String column : rawColumns) {
            columns.add(quote(column));
        }
        String table = quote(record.getTable());
        String sql = buildDeleteSql(table, columns);
        if (sql == null) {
            LOG.warn("目标库不支持删除，已跳过：table={}, op={}", record.getTable(), record.getOperation());
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < rawColumns.size(); i++) {
                statement.setObject(i + 1, toJdbcValue(node.get(rawColumns.get(i))));
            }
            statement.executeUpdate();
            connection.commit();
        }
    }

    /** 删除条件列：优先单列主键，其次 before 全字段。 */
    private List<String> deleteColumns(ObjectNode node) {
        List<String> columns = new ArrayList<>();
        if (node.hasNonNull(DEFAULT_KEY_COLUMN)) {
            columns.add(DEFAULT_KEY_COLUMN);
            return columns;
        }
        return fieldNames(node);
    }

    /** 获取或创建批次缓冲。 */
    private TableBuffer bufferOf(PreparedStatementHolder holder) {
        return buffers.computeIfAbsent(holder.getSql(), key -> new TableBuffer(key));
    }

    /** 按时间间隔刷写所有批次。 */
    private void flushIfDue() throws SQLException {
        if (flushIntervalMs <= 0L || buffers.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (TableBuffer buffer : new ArrayList<>(buffers.values())) {
            if (buffer.pending() > 0 && now - buffer.lastFlushMs() >= flushIntervalMs) {
                flush(buffer);
            }
        }
    }

    /** 刷写全部批次。 */
    private void flushAll() throws SQLException {
        if (buffers == null) {
            return;
        }
        for (TableBuffer buffer : new ArrayList<>(buffers.values())) {
            flush(buffer);
        }
    }

    /** 刷写单个批次。 */
    private void flush(TableBuffer buffer) throws SQLException {
        if (buffer.pending() == 0) {
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement(buffer.sql())) {
            for (Object[] row : buffer.rows()) {
                for (int i = 0; i < row.length; i++) {
                    statement.setObject(i + 1, row[i]);
                }
                statement.addBatch();
            }
            statement.executeBatch();
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            buffer.clear();
        }
    }

    /**
     * 一次插入语句的构建结果。
     */
    public static final class PreparedStatementHolder {

        /** 已加引号的表名。 */
        private final String table;

        /** 已加引号的列名。 */
        private final List<String> columns;

        /** 未加引号的原始列名。 */
        private final List<String> rawColumns;

        /** 完整插入 SQL。 */
        private final String sql;

        /** 构造结果。 */
        PreparedStatementHolder(String table, List<String> rawColumns, List<String> columns, String sql) {
            this.table = table;
            this.rawColumns = List.copyOf(rawColumns);
            this.columns = List.copyOf(columns);
            this.sql = sql;
        }

        /** 获取表名。 */
        public String getTable() {
            return table;
        }

        /** 获取加引号的列名。 */
        public List<String> getColumns() {
            return columns;
        }

        /** 获取原始列名。 */
        public List<String> getRawColumns() {
            return rawColumns;
        }

        /** 获取 SQL。 */
        public String getSql() {
            return sql;
        }
    }

    /**
     * 单表待写入批次。
     */
    private static final class TableBuffer {

        /** 插入 SQL。 */
        private final String sql;

        /** 待写入行。 */
        private final List<Object[]> rows = new ArrayList<>();

        /** 最近一次刷写时间。 */
        private long lastFlushMs = System.currentTimeMillis();

        /** 构造批次。 */
        TableBuffer(String sql) {
            this.sql = sql;
        }

        /** 追加一行。 */
        void add(Object[] row) {
            rows.add(row);
        }

        /** 当前待写入行数。 */
        int pending() {
            return rows.size();
        }

        /** 最近刷写时间。 */
        long lastFlushMs() {
            return lastFlushMs;
        }

        /** 获取 SQL。 */
        String sql() {
            return sql;
        }

        /** 获取待写入行。 */
        List<Object[]> rows() {
            return rows;
        }

        /** 清空批次。 */
        void clear() {
            rows.clear();
            lastFlushMs = System.currentTimeMillis();
        }
    }
}
