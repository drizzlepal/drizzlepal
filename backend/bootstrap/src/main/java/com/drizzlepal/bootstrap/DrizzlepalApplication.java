package com.drizzlepal.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@SpringBootApplication(scanBasePackages = "com.drizzlepal")
public class DrizzlepalApplication {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalApplication.class, args);
    }

}
