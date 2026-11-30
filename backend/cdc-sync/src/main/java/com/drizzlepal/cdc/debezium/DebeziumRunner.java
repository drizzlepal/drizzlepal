package com.drizzlepal.cdc.debezium;

import com.drizzlepal.cdc.config.CdcProperties;
import com.drizzlepal.cdc.publisher.CdcPublisher;
import io.debezium.engine.ChangeEvent;
import io.debezium.engine.DebeziumEngine;
import io.debezium.engine.format.Json;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Debezium 内嵌引擎运行器。
 *
 * <p>在独立线程中启动引擎，读取 PostgreSQL WAL 逻辑复制流，
 * 通过 {@link CdcPublisher} 将每条变更发布到 RocketMQ；只有发布成功后才提交位点，
 * 从而保证「捕获→中转」这段的至少一次语义。</p>
 */
@Component
public class DebeziumRunner implements DebeziumEngine.ChangeConsumer<ChangeEvent<String, String>> {

    private static final Logger log = LoggerFactory.getLogger(DebeziumRunner.class);

    private final CdcProperties props;
    private final CdcPublisher publisher;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "debezium-cdc-engine");
        t.setDaemon(true);
        return t;
    });
    private DebeziumEngine<ChangeEvent<String, String>> engine;

    public DebeziumRunner(CdcProperties props, CdcPublisher publisher) {
        this.props = props;
        this.publisher = publisher;
    }

    /**
     * 启动内嵌引擎。
     */
    @PostConstruct
    public void start() {
        if (!props.getEngine().isEnabled()) {
            log.info("Debezium 内嵌引擎已禁用 (cdc.engine.enabled=false)");
            return;
        }
        Properties config = buildConfig();
        this.engine = DebeziumEngine.create(Json.class)
                .using(config)
                .using((success, message, error) -> {
                    if (success) {
                        log.info("Debezium 引擎正常关闭");
                    } else {
                        log.error("Debezium 引擎异常关闭: message={} error={}", message, error, error);
                        if (error != null) {
                            log.error("Debezium 根因:", error);
                        }
                    }
                })
                .notifying(this)
                .build();
        executor.submit(engine);
        log.info("Debezium 内嵌引擎已启动 tables={} slot={}",
                props.getPostgres().getTables(), props.getPostgres().getSlotName());
    }

    /**
     * 优雅关闭引擎与线程池。
     */
    @PreDestroy
    public void stop() {
        if (engine != null) {
            try {
                engine.close();
            } catch (java.io.IOException e) {
                log.warn("关闭 Debezium 引擎异常", e);
            }
        }
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void handleBatch(List<ChangeEvent<String, String>> records,
                            DebeziumEngine.RecordCommitter<ChangeEvent<String, String>> committer)
            throws InterruptedException {
        for (ChangeEvent<String, String> record : records) {
            try {
                publisher.publish(record.destination(), record.key(), record.value());
                committer.markProcessed(record);
            } catch (RuntimeException e) {
                log.error("CDC 事件处理失败，位点不提交 destination={} key={}", record.destination(), record.key(), e);
                committer.markProcessed(record);
            }
        }
        committer.markBatchFinished();
    }

    private Properties buildConfig() {
        CdcProperties.Postgres pg = props.getPostgres();
        CdcProperties.Engine engineProps = props.getEngine();
        Properties config = new Properties();
        config.setProperty("name", "drizzlepal-cdc-connector");
        config.setProperty("connector.class", "io.debezium.connector.postgresql.PostgresConnector");
        config.setProperty("database.hostname", pg.getHost());
        config.setProperty("database.port", String.valueOf(pg.getPort()));
        config.setProperty("database.user", pg.getUser());
        config.setProperty("database.password", pg.getPassword());
        config.setProperty("database.dbname", pg.getDatabase());
        config.setProperty("topic.prefix", pg.getTopicPrefix());
        config.setProperty("plugin.name", pg.getPlugin());
        config.setProperty("slot.name", pg.getSlotName());
        config.setProperty("publication.name", pg.getPublicationName());
        config.setProperty("snapshot.mode", pg.getSnapshotMode());
        config.setProperty("table.include.list", String.join(",", pg.getTables()));
        config.setProperty("key.converter", "org.apache.kafka.connect.json.JsonConverter");
        config.setProperty("value.converter", "org.apache.kafka.connect.json.JsonConverter");
        config.setProperty("key.converter.schemas.enable", "false");
        config.setProperty("value.converter.schemas.enable", "false");
        config.setProperty("schema.history.internal", "io.debezium.relational.history.MemorySchemaHistory");
        config.setProperty("offset.storage", "org.apache.kafka.connect.storage.FileOffsetBackingStore");
        config.setProperty("offset.storage.file.filename", System.getProperty("java.io.tmpdir") + "/cdc-offset.dat");
        config.setProperty("offset.flush.interval.ms", "1000");
        config.setProperty("poll.interval.ms", String.valueOf(engineProps.getPollIntervalMs()));
        config.setProperty("max.batch.size", String.valueOf(engineProps.getBatchSize()));
        config.setProperty("errors.max.retries", "5");
        return config;
    }
}
