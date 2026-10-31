package com.drizzlepal.domains.audit.infrastructure.controller;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

@SpringBootConfiguration
@ComponentScan(basePackages = { "com.drizzlepal.domains.audit.infrastructure.controller" })
@EnableAutoConfiguration
public class TestWebMvcApplication {

}
