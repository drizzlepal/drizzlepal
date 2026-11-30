package com.drizzlepal.cdc.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * CDC 同步服务配置属性，对应 application.yml 中的 cdc.* 前缀。
 */
@ConfigurationProperties(prefix = "cdc")
public class CdcProperties {

    private final Postgres postgres = new Postgres();
    private final RocketMq rocketMq = new RocketMq();
    private final MySql mySql = new MySql();
    private final Engine engine = new Engine();

    public Postgres getPostgres() {
        return postgres;
    }

    public RocketMq getRocketMq() {
        return rocketMq;
    }

    public MySql getMySql() {
        return mySql;
    }

    public Engine getEngine() {
        return engine;
    }

    /** PostgreSQL 源库与 Debezium 逻辑复制配置。 */
    public static class Postgres {
        private String host = "127.0.0.1";
        private int port = 15440;
        private String database = "drizzlepal";
        private String user;
        private String password;
        private String topicPrefix = "drizzlepal";
        private String slotName = "dp_cdc_slot";
        private String publicationName = "dp_cdc_publication";
        private String plugin = "pgoutput";
        private String snapshotMode = "initial";
        private List<String> tables = List.of("public.content");

        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        public String getDatabase() { return database; }
        public void setDatabase(String database) { this.database = database; }
        public String getUser() { return user; }
        public void setUser(String user) { this.user = user; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getTopicPrefix() { return topicPrefix; }
        public void setTopicPrefix(String topicPrefix) { this.topicPrefix = topicPrefix; }
        public String getSlotName() { return slotName; }
        public void setSlotName(String slotName) { this.slotName = slotName; }
        public String getPublicationName() { return publicationName; }
        public void setPublicationName(String publicationName) { this.publicationName = publicationName; }
        public String getPlugin() { return plugin; }
        public void setPlugin(String plugin) { this.plugin = plugin; }
        public String getSnapshotMode() { return snapshotMode; }
        public void setSnapshotMode(String snapshotMode) { this.snapshotMode = snapshotMode; }
        public List<String> getTables() { return tables; }
        public void setTables(List<String> tables) { this.tables = tables; }
    }

    /** RocketMQ 中转配置。 */
    public static class RocketMq {
        private String nameServer = "127.0.0.1:9876";
        private String producerGroup = "cdc-sync-producer";
        private String consumerGroup = "cdc-sync-mysql-sink";
        private String topic = "cdc-changes";

        public String getNameServer() { return nameServer; }
        public void setNameServer(String nameServer) { this.nameServer = nameServer; }
        public String getProducerGroup() { return producerGroup; }
        public void setProducerGroup(String producerGroup) { this.producerGroup = producerGroup; }
        public String getConsumerGroup() { return consumerGroup; }
        public void setConsumerGroup(String consumerGroup) { this.consumerGroup = consumerGroup; }
        public String getTopic() { return topic; }
        public void setTopic(String topic) { this.topic = topic; }
    }

    /** MySQL 目标库配置。 */
    public static class MySql {
        private String url = "jdbc:mysql://127.0.0.1:13306/drizzlepal_cdc?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai";
        private String user;
        private String password;
        private String schema = "drizzlepal_cdc";

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        public String getUser() { return user; }
        public void setUser(String user) { this.user = user; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getSchema() { return schema; }
        public void setSchema(String schema) { this.schema = schema; }
    }

    /** 内嵌引擎运行参数。 */
    public static class Engine {
        private boolean enabled = true;
        private int pollIntervalMs = 1000;
        private int batchSize = 500;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public int getPollIntervalMs() { return pollIntervalMs; }
        public void setPollIntervalMs(int pollIntervalMs) { this.pollIntervalMs = pollIntervalMs; }
        public int getBatchSize() { return batchSize; }
        public void setBatchSize(int batchSize) { this.batchSize = batchSize; }
    }
}
