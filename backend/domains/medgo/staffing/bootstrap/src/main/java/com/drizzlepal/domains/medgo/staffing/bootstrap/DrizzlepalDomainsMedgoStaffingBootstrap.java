package com.drizzlepal.domains.medgo.staffing.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.medgo.staffing")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.medgo.staffing")
public class DrizzlepalDomainsMedgoStaffingBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsMedgoStaffingBootstrap.class, args);
    }

}