package com.drizzlepal.domains.tool.infrastructure.controller;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

@SpringBootConfiguration
@ComponentScan(basePackages = { "com.drizzlepal.domains.tool.infrastructure.controller" })
@EnableAutoConfiguration
public class TestWebMvcApplication {

}
