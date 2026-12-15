package com.drizzlepal.flink.cdc.sink;

import com.drizzlepal.flink.cdc.config.CdcPipelineConfig;
import com.drizzlepal.flink.cdc.model.CdcRecord;

import java.util.Collections;
import java.util.List;

/**
 * MySQL Sink 工厂。
 *
 * <p>
 * 按记录表名与 after JSON 的字段名动态生成 {@code INSERT ... ON DUPLICATE KEY UPDATE}（UPSERT），删除事件按主键（缺省 id，
 * 无 id 时退化为 before 全字段匹配）执行 {@code DELETE}。
 * </p>
 */
public final class MySqlSinkFactory {

    /** Sink 算子名称。 */
    public static final String SINK_NAME = "mysql-upsert-sink";

    /** 工具类禁止实例化。 */
    private MySqlSinkFactory() {
    }

    /**
     * 创建 MySQL UPSERT Sink。
     *
     * @param config
     *        MySQL 写入配置
     * @return Sink 算子（构建阶段不建立连接）
     */
    public static org.apache.flink.streaming.api.functions.sink.SinkFunction<CdcRecord> create(
            CdcPipelineConfig.MySqlConfig config) {
        CdcPipelineConfig.MySqlSinkConfig sink = config.getSink() == null
                ? new CdcPipelineConfig.MySqlSinkConfig() : config.getSink();
        return new MySqlUpsertSink(config.getJdbcUrl(), config.getUsername(), config.getPassword(),
                sink.getBatchSize(), sink.getFlushIntervalMs());
    }

    /**
     * 读取配置的 Sink 并行度。
     *
     * @param config
     *        MySQL 写入配置
     * @return 并行度
     */
    public static int parallelism(CdcPipelineConfig.MySqlConfig config) {
        return config.getSink() == null ? 1 : Math.max(1, config.getSink().getParallelism());
    }

    /**
     * MySQL UPSERT 算子。
     */
    private static final class MySqlUpsertSink extends AbstractJdbcUpsertSink {

        /** 序列化版本号。 */
        private static final long serialVersionUID = 1L;

        /** 构造算子。 */
        MySqlUpsertSink(String jdbcUrl, String username, String password, int batchSize, long flushIntervalMs) {
            super(jdbcUrl, username, password, batchSize, flushIntervalMs);
        }

        /**
         * 构建 UPSERT 语句。
         *
         * @param qualifiedTable
         *        已加引号的表名
         * @param columns
         *        已加引号的列名
         * @return UPSERT SQL
         */
        @Override
        protected String buildInsertSql(String qualifiedTable, List<String> columns) {
            StringBuilder sql = new StringBuilder(128);
            sql.append("INSERT INTO ").append(qualifiedTable).append(" (")
                    .append(String.join(", ", columns)).append(") VALUES (")
                    .append(String.join(", ", Collections.nCopies(columns.size(), "?")))
                    .append(") ON DUPLICATE KEY UPDATE ");
            for (int i = 0; i < columns.size(); i++) {
                if (i > 0) {
                    sql.append(", ");
                }
                sql.append(columns.get(i)).append(" = VALUES(").append(columns.get(i)).append(')');
            }
            return sql.toString();
        }

        /**
         * 构建删除语句。
         *
         * @param qualifiedTable
         *        已加引号的表名
         * @param columns
         *        已加引号的删除条件列
         * @return 删除 SQL
         */
        @Override
        protected String buildDeleteSql(String qualifiedTable, List<String> columns) {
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
         * MySQL 标识符引号。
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
