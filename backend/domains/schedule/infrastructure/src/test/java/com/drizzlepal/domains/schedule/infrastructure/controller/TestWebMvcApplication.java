package com.drizzlepal.domains.schedule.infrastructure.controller;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

@SpringBootConfiguration
@ComponentScan(basePackages = { "com.drizzlepal.domains.schedule.infrastructure.controller",
        "com.drizzlepal.domains.schedule.infrastructure.controller.admin" })
@EnableAutoConfiguration
public class TestWebMvcApplication {

}
