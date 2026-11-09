package com.drizzlepal.domains.auth.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.auth")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.auth")
public class DrizzlepalDomainsAuthBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsAuthBootstrap.class, args);
    }

}