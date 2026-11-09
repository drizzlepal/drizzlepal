package com.drizzlepal.domains.audit.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * audit 域微服务启动入口：采集/查询/清理与运行日志 Appender 随本服务生命周期运行。
 */
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.audit")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.audit")
public class DrizzlepalDomainsAuditBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsAuditBootstrap.class, args);
    }

}
