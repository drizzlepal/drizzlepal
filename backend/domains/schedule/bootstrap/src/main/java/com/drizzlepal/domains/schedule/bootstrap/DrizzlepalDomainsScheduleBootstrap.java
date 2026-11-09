package com.drizzlepal.domains.schedule.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.schedule")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.schedule")
public class DrizzlepalDomainsScheduleBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsScheduleBootstrap.class, args);
    }

}
