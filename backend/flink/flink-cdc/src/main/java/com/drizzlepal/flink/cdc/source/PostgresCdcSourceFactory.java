package com.drizzlepal.flink.cdc.source;

import com.drizzlepal.flink.cdc.config.CdcPipelineConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * PostgreSQL CDC 源工厂。
 *
 * <p>
 * 基于 Flink CDC 3.1.0 的 {@code PostgresIncrementalSource} 创建全量 + 增量一体化源，输出 Debezium JSON 文本， 交由下游
 * {@code SchemaEvolutionHandler} 统一解析。
 * </p>
 */
public final class PostgresCdcSourceFactory {

    /** 源算子名称。 */
    public static final String SOURCE_NAME = "postgres-cdc-source";

    /** 启动模式：全量 + 增量。 */
    private static final String MODE_INITIAL = "initial";

    /** 启动模式：仅增量（从最新位点开始）。 */
    private static final String MODE_LATEST = "latest";

    /** 启动模式：仅增量（从最早位点开始）。 */
    private static final String MODE_EARLIEST = "earliest";

    /** 启动模式：仅全量。 */
    private static final String MODE_SNAPSHOT = "snapshot";

    /** 时间戳启动模式前缀。 */
    private static final String MODE_TIMESTAMP_PREFIX = "timestamp:";

    /** 工具类禁止实例化。 */
    private PostgresCdcSourceFactory() {
    }

    /**
     * 创建 PostgreSQL CDC 源。
     *
     * @param env
     *        Flink 执行环境
     * @param config
     *        管道配置
     * @return 输出 Debezium JSON 文本的源
     */
    public static org.apache.flink.streaming.api.datastream.DataStreamSource<String> create(
            org.apache.flink.streaming.api.environment.StreamExecutionEnvironment env,
            CdcPipelineConfig config) {
        CdcPipelineConfig.PostgresConfig postgres = requirePostgres(config);
        String[] tables = tableNames(config);
        org.apache.flink.cdc.connectors.postgres.source.PostgresSourceBuilder.PostgresIncrementalSource<String> source =
                org.apache.flink.cdc.connectors.postgres.source.PostgresSourceBuilder.PostgresIncrementalSource
                        .<String>builder()
                        .hostname(postgres.getHostname())
                        .port(postgres.getPort())
                        .database(postgres.getDatabaseName())
                        .username(postgres.getUsername())
                        .password(postgres.getPassword())
                        .slotName(postgres.getSlotName())
                        .decodingPluginName(postgres.getDecodingPluginName())
                        .schemaList(postgres.getSchemaName())
                        .tableList(tables)
                        .includeSchemaChanges(true)
                        .startupOptions(startupOptions(postgres))
                        .deserializer(new org.apache.flink.cdc.debezium.JsonDebeziumDeserializationSchema())
                        .build();
        return env.fromSource(source, org.apache.flink.api.common.eventtime.WatermarkStrategy.noWatermarks(), SOURCE_NAME)
                .setParallelism(postgres.getScan().getParallelism());
    }

    /**
     * 把配置中的启动模式映射为 Flink CDC 的启动位点选项。
     *
     * @param postgres
     *        PostgreSQL 源配置
     * @return 启动位点选项
     */
    public static org.apache.flink.cdc.connectors.base.options.StartupOptions startupOptions(
            CdcPipelineConfig.PostgresConfig postgres) {
        String mode = postgres.getStartup() == null ? MODE_INITIAL : postgres.getStartup().getMode();
        String normalized = mode == null ? MODE_INITIAL : mode.trim().toLowerCase();
        if (MODE_LATEST.equals(normalized)) {
            return org.apache.flink.cdc.connectors.base.options.StartupOptions.latest();
        }
        if (MODE_EARLIEST.equals(normalized)) {
            return org.apache.flink.cdc.connectors.base.options.StartupOptions.earliest();
        }
        if (MODE_SNAPSHOT.equals(normalized)) {
            return org.apache.flink.cdc.connectors.base.options.StartupOptions.snapshot();
        }
        if (normalized.startsWith(MODE_TIMESTAMP_PREFIX)) {
            long timestamp = Long.parseLong(normalized.substring(MODE_TIMESTAMP_PREFIX.length()).trim());
            return org.apache.flink.cdc.connectors.base.options.StartupOptions.timestamp(timestamp);
        }
        if (MODE_INITIAL.equals(normalized) || normalized.isEmpty()) {
            return org.apache.flink.cdc.connectors.base.options.StartupOptions.initial();
        }
        throw new IllegalArgumentException("不支持的 postgres.startup.mode：" + mode
                + "（可选 initial / latest / earliest / snapshot / timestamp:<ms>）");
    }

    /**
     * 读取并校验同步表清单。
     *
     * @param config
     *        管道配置
     * @return schema.table 形式的表名数组
     */
    public static String[] tableNames(CdcPipelineConfig config) {
        List<String> names = new ArrayList<>();
        if (config != null && config.getFlink() != null && config.getFlink().getTables() != null) {
            for (CdcPipelineConfig.TableConfig table : config.getFlink().getTables()) {
                if (table != null && table.getName() != null && !table.getName().isBlank()) {
                    names.add(table.getName().trim());
                }
            }
        }
        if (names.isEmpty()) {
            throw new IllegalArgumentException("未配置任何同步表（flink.cdc.tables 为空）");
        }
        return names.toArray(new String[0]);
    }

    /** 校验并返回 PostgreSQL 源配置。 */
    private static CdcPipelineConfig.PostgresConfig requirePostgres(CdcPipelineConfig config) {
        if (config == null || config.getFlink() == null || config.getFlink().getCdc() == null
                || config.getFlink().getCdc().getPostgres() == null) {
            throw new IllegalArgumentException("缺少 flink.cdc.postgres 配置");
        }
        return config.getFlink().getCdc().getPostgres();
    }
}
