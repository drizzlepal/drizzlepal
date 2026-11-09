package com.drizzlepal.domains.content.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.content")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.content")
public class DrizzlepalDomainsContentBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsContentBootstrap.class, args);
    }

}
