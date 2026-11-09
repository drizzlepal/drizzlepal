package com.drizzlepal.domains.medgo.shift.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.medgo.shift")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.medgo.shift")
public class DrizzlepalDomainsMedgoShiftBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsMedgoShiftBootstrap.class, args);
    }

}