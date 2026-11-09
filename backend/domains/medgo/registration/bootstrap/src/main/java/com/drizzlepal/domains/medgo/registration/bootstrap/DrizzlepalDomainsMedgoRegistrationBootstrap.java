package com.drizzlepal.domains.medgo.registration.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.medgo.registration")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.medgo.registration")
public class DrizzlepalDomainsMedgoRegistrationBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsMedgoRegistrationBootstrap.class, args);
    }

}