package com.drizzlepal.domains.workflow.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 工作流启动类。 */
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.workflow")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.workflow")
public class DrizzlepalDomainsWorkflowBootstrap {

    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsWorkflowBootstrap.class, args);
    }

}