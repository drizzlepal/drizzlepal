package com.drizzlepal.domains.risk.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 风控域微服务启动入口：风险规则管理与风险判定门面随本服务生命周期运行。
 */
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.risk")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.risk")
public class DrizzlepalDomainsRiskBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsRiskBootstrap.class, args);
    }

}
