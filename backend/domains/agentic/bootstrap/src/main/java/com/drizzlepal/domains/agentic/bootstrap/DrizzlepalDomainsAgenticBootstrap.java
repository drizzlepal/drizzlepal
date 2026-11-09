package com.drizzlepal.domains.agentic.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import lombok.extern.slf4j.Slf4j;

/** Agentic域引导类。 */
@Slf4j
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.agentic")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.agentic")
public class DrizzlepalDomainsAgenticBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsAgenticBootstrap.class, args);
    }

}