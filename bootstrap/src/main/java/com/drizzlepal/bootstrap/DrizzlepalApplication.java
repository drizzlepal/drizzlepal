package com.drizzlepal.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.liquibase.LiquibaseAutoConfiguration;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@SpringBootApplication(scanBasePackages = "com.drizzlepal", exclude = LiquibaseAutoConfiguration.class)
public class DrizzlepalApplication {

    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalApplication.class, args);
    }

}
