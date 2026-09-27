package com.drizzlepal.domains.medgo.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.medgo")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.medgo")
public class DrizzlepalDomainsMedgoBootstrap {

    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsMedgoBootstrap.class, args);
    }

}