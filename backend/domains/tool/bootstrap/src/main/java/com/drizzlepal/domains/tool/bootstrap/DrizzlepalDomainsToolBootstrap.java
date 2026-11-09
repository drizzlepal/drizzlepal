package com.drizzlepal.domains.tool.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.tool")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.tool")
public class DrizzlepalDomainsToolBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsToolBootstrap.class, args);
    }

}
