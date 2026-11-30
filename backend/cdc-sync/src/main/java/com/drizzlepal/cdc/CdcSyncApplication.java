package com.drizzlepal.cdc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * CDC 同步服务启动类。
 *
 * <p>职责：以 Debezium 内嵌引擎捕获 PostgreSQL 变更，经 RocketMQ 中转，最终幂等写入 MySQL。</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class CdcSyncApplication {

    public static void main(String[] args) {
        SpringApplication.run(CdcSyncApplication.class, args);
    }
}
