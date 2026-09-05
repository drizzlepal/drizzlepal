package com.drizzlepal.domains.taskcenter.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 任务中心启动类。 */
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.taskcenter")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.taskcenter")
public class DrizzlepalDomainsTaskCenterBootstrap {

    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsTaskCenterBootstrap.class, args);
    }

}
