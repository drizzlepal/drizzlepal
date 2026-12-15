package com.drizzlepal.flink.audit.sink;

import com.drizzlepal.flink.audit.config.AuditAnalyticsConfig;
import com.drizzlepal.flink.audit.model.AuditMetrics;

import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.functions.sink.RichSinkFunction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 审计指标 MySQL 写入算子。
 *
 * <p>把窗口聚合指标批量写入 MySQL 实时聚合表，按窗口粒度路由到不同表
 * （{@code audit_metrics_10s}/{@code audit_metrics_1min}/{@code audit_metrics_1hour}）。
 * 连接与 PreparedStatement 只在 {@link #open(Configuration)} 中创建，按 {@link #BATCH_SIZE} 批量提交，
 * 算子关闭时刷新剩余批次，避免每条记录一次网络往返。</p>
 */
public class MySqlMetricsSink extends RichSinkFunction<AuditMetrics> {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(MySqlMetricsSink.class);

    /** 批量提交阈值。 */
    public static final int BATCH_SIZE = 100;

    /** 插入语句模板，表名由窗口粒度决定。 */
    private static final String INSERT_SQL = "INSERT INTO %s (window_name, module, metrics_json, cnt, "
            + "error_cnt, unique_users, p50_ms, p95_ms, p99_ms, ts_ms) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    /** JDBC 连接串。 */
    private final String jdbcUrl;

    /** 数据库用户名。 */
    private final String username;

    /** 数据库密码。 */
    private final String password;

    /** 可用聚合表列表。 */
    private final List<String> tables;

    /** JDBC 连接，仅在 open() 中建立。 */
    private transient Connection connection;

    /** 按表缓存的 PreparedStatement。 */
    private transient Map<String, PreparedStatement> statements;

    /** 未提交的批次条数。 */
    private transient int pending;

    /**
     * 构造函数。
     *
     * @param jdbcUrl  JDBC 连接串
     * @param username 数据库用户名
     * @param password 数据库密码
     * @param tables   可用聚合表列表
     */
    public MySqlMetricsSink(String jdbcUrl, String username, String password, List<String> tables) {
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
        this.tables = tables;
    }

    /**
     * 建立数据库连接，运行期只执行一次。
     *
     * @param parameters 算子配置
     * @throws Exception 连接失败时抛出
     */
    @Override
    public void open(Configuration parameters) throws Exception {
        super.open(parameters);
        statements = new HashMap<>();
        pending = 0;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            LOG.warn("未在类路径中找到 MySQL 驱动，将依赖 JDBC SPI 自动发现：{}", e.getMessage());
        }
        connection = DriverManager.getConnection(jdbcUrl, username, password);
        connection.setAutoCommit(false);
        LOG.info("审计指标 MySQL Sink 已连接：{}", jdbcUrl);
    }

    /**
     * 写入一条窗口指标。
     *
     * @param value   窗口指标
     * @param context Sink 上下文
     * @throws Exception 写入失败时抛出
     */
    @Override
    public void invoke(AuditMetrics value, Context context) throws Exception {
        if (value == null) {
            return;
        }
        String table = MetricsSink.tableForWindow(value.getWindow(), tables);
        PreparedStatement statement = statements.get(table);
        if (statement == null) {
            statement = connection.prepareStatement(String.format(INSERT_SQL, table));
            statements.put(table, statement);
        }
        bind(statement, value);
        statement.addBatch();
        pending++;
        if (pending >= BATCH_SIZE) {
            flush();
        }
    }

    /**
     * 关闭算子前刷新剩余批次并释放资源。
     *
     * @throws Exception 关闭失败时抛出
     */
    @Override
    public void close() throws Exception {
        try {
            flush();
        } finally {
            if (statements != null) {
                for (PreparedStatement statement : statements.values()) {
                    statement.close();
                }
                statements.clear();
            }
            if (connection != null) {
                connection.close();
            }
        }
        super.close();
    }

    /**
     * 绑定指标字段到 PreparedStatement。
     *
     * @param statement 预处理语句
     * @param value     窗口指标
     * @throws SQLException 绑定失败时抛出
     */
    private void bind(PreparedStatement statement, AuditMetrics value) throws SQLException {
        statement.setString(1, value.getWindow());
        statement.setString(2, value.getModule());
        statement.setString(3, JsonSerializers.toJson(value.getMetrics()));
        statement.setLong(4, value.getCount());
        statement.setLong(5, value.getErrorCount());
        statement.setLong(6, value.getUniqueUsers());
        statement.setDouble(7, value.getP50LatencyMs());
        statement.setDouble(8, value.getP95LatencyMs());
        statement.setDouble(9, value.getP99LatencyMs());
        statement.setLong(10, value.getTsMs());
    }

    /**
     * 提交当前批次。
     *
     * @throws SQLException 提交失败时抛出
     */
    private void flush() throws SQLException {
        if (pending <= 0 || statements == null || statements.isEmpty()) {
            return;
        }
        for (PreparedStatement statement : statements.values()) {
            statement.executeBatch();
        }
        connection.commit();
        pending = 0;
    }
}
