package com.drizzlepal.flink.cdc.sink;

import com.drizzlepal.flink.cdc.config.CdcPipelineConfig;
import com.drizzlepal.flink.cdc.model.CdcRecord;

import java.util.Collections;
import java.util.List;

/**
 * Doris Sink 工厂。
 *
 * <p>
 * 通过 Doris 的 MySQL 协议端口（FE 查询端口，默认 9030）以 JDBC 批量写入：Unique Key 表上的 {@code INSERT} 即为 UPSERT，
 * 删除事件在 {@code enable-delete=true} 时按条件执行 {@code DELETE}。
 * </p>
 *
 * <p>
 * 配置中的 {@code fenodes} 为 HTTP 端口（默认 8030），本工厂只取其主机并改用查询端口；如需使用其它端口，可直接在 fenodes 中写明。
 * </p>
 */
public final class DorisSinkFactory {

    /** Sink 算子名称。 */
    public static final String SINK_NAME = "doris-upsert-sink";

    /** Doris FE MySQL 协议默认端口。 */
    public static final int DEFAULT_QUERY_PORT = 9030;

    /** Doris FE HTTP 端口，出现该端口时替换为查询端口。 */
    public static final int DEFAULT_HTTP_PORT = 8030;

    /** 工具类禁止实例化。 */
    private DorisSinkFactory() {
    }

    /**
     * 创建 Doris Sink。
     *
     * @param config
     *        Doris 写入配置
     * @return Sink 算子（构建阶段不建立连接）
     */
    public static org.apache.flink.streaming.api.functions.sink.SinkFunction<CdcRecord> create(
            CdcPipelineConfig.DorisConfig config) {
        CdcPipelineConfig.DorisSinkConfig sink = config.getSink() == null
                ? new CdcPipelineConfig.DorisSinkConfig() : config.getSink();
        return new DorisUpsertSink(jdbcUrl(config), config.getUsername(), config.getPassword(),
                sink.getBatchSize(), sink.getBatchIntervalMs(), sink.isEnableDelete());
    }

    /**
     * 由 fenodes 推导 JDBC 连接地址。
     *
     * @param config
     *        Doris 写入配置
     * @return JDBC 连接地址
     */
    public static String jdbcUrl(CdcPipelineConfig.DorisConfig config) {
        String fenodes = config.getFenodes() == null ? "" : config.getFenodes().trim();
        String first = fenodes.isEmpty() ? "localhost" : fenodes.split(",")[0].trim();
        String host = first;
        int port = DEFAULT_QUERY_PORT;
        int colon = first.lastIndexOf(':');
        if (colon > 0) {
            host = first.substring(0, colon);
            try {
                int configured = Integer.parseInt(first.substring(colon + 1).trim());
                port = configured == DEFAULT_HTTP_PORT ? DEFAULT_QUERY_PORT : configured;
            } catch (NumberFormatException e) {
                port = DEFAULT_QUERY_PORT;
            }
        }
        String database = config.getDatabase() == null ? "" : config.getDatabase();
        return "jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=false&serverTimezone=UTC";
    }

    /**
     * Doris UPSERT 算子。
     */
    private static final class DorisUpsertSink extends AbstractJdbcUpsertSink {

        /** 序列化版本号。 */
        private static final long serialVersionUID = 1L;

        /** 是否允许删除。 */
        private final boolean enableDelete;

        /** 构造算子。 */
        DorisUpsertSink(String jdbcUrl, String username, String password, int batchSize, long flushIntervalMs,
                boolean enableDelete) {
            super(jdbcUrl, username, password, batchSize, flushIntervalMs);
            this.enableDelete = enableDelete;
        }

        /**
         * 构建 UPSERT 语句（Doris Unique Key 表的 INSERT 即 UPSERT）。
         *
         * @param qualifiedTable
         *        已加引号的表名
         * @param columns
         *        已加引号的列名
         * @return UPSERT SQL
         */
        @Override
        protected String buildInsertSql(String qualifiedTable, List<String> columns) {
            return "INSERT INTO " + qualifiedTable + " (" + String.join(", ", columns) + ") VALUES ("
                    + String.join(", ", Collections.nCopies(columns.size(), "?")) + ")";
        }

        /**
         * 构建删除语句。
         *
         * @param qualifiedTable
         *        已加引号的表名
         * @param columns
         *        已加引号的删除条件列
         * @return 删除 SQL；未开启删除时返回 null
         */
        @Override
        protected String buildDeleteSql(String qualifiedTable, List<String> columns) {
            if (!enableDelete) {
                return null;
            }
            StringBuilder sql = new StringBuilder(96);
            sql.append("DELETE FROM ").append(qualifiedTable).append(" WHERE ");
            for (int i = 0; i < columns.size(); i++) {
                if (i > 0) {
                    sql.append(" AND ");
                }
                sql.append(columns.get(i)).append(" = ?");
            }
            return sql.toString();
        }

        /**
         * Doris 标识符引号。
         *
         * @param identifier
         *        原始标识符
         * @return 加引号的标识符
         */
        @Override
        protected String quote(String identifier) {
            return "`" + identifier + "`";
        }
    }
}
