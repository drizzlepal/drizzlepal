package com.drizzlepal.flink.cdc.sink;

import com.drizzlepal.flink.cdc.config.CdcPipelineConfig;
import com.drizzlepal.flink.cdc.model.CdcRecord;

import java.util.Collections;
import java.util.List;

/**
 * ClickHouse Sink 工厂。
 *
 * <p>
 * 通过 ClickHouse JDBC 接口批量 {@code INSERT}：目标表通常使用 {@code ReplacingMergeTree} 以 ORDER BY 键去重，
 * 因此重复写入等价于 UPSERT。ClickHouse 的删除是异步 mutation，本算子不支持删除事件，删除记录会被跳过并记录告警。
 * </p>
 */
public final class ClickHouseSinkFactory {

    /** Sink 算子名称。 */
    public static final String SINK_NAME = "clickhouse-sink";

    /** 工具类禁止实例化。 */
    private ClickHouseSinkFactory() {
    }

    /**
     * 创建 ClickHouse Sink。
     *
     * @param config
     *        ClickHouse 写入配置
     * @return Sink 算子（构建阶段不建立连接）
     */
    public static org.apache.flink.streaming.api.functions.sink.SinkFunction<CdcRecord> create(
            CdcPipelineConfig.ClickHouseConfig config) {
        CdcPipelineConfig.ClickHouseSinkConfig sink = config.getSink() == null
                ? new CdcPipelineConfig.ClickHouseSinkConfig() : config.getSink();
        return new ClickHouseInsertSink(config.getJdbcUrl(), config.getUsername(), config.getPassword(),
                sink.getBatchSize(), sink.getFlushIntervalMs());
    }

    /**
     * ClickHouse 批量插入算子。
     */
    private static final class ClickHouseInsertSink extends AbstractJdbcUpsertSink {

        /** 序列化版本号。 */
        private static final long serialVersionUID = 1L;

        /** 构造算子。 */
        ClickHouseInsertSink(String jdbcUrl, String username, String password, int batchSize, long flushIntervalMs) {
            super(jdbcUrl, username, password, batchSize, flushIntervalMs);
        }

        /**
         * 构建插入语句。
         *
         * @param qualifiedTable
         *        已加引号的表名
         * @param columns
         *        已加引号的列名
         * @return 插入 SQL
         */
        @Override
        protected String buildInsertSql(String qualifiedTable, List<String> columns) {
            return "INSERT INTO " + qualifiedTable + " (" + String.join(", ", columns) + ") VALUES ("
                    + String.join(", ", Collections.nCopies(columns.size(), "?")) + ")";
        }

        /**
         * ClickHouse 不支持同步删除，返回 null 表示跳过。
         *
         * @param qualifiedTable
         *        已加引号的表名
         * @param columns
         *        已加引号的删除条件列
         * @return 恒为 null
         */
        @Override
        protected String buildDeleteSql(String qualifiedTable, List<String> columns) {
            return null;
        }

        /**
         * ClickHouse 标识符引号。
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
