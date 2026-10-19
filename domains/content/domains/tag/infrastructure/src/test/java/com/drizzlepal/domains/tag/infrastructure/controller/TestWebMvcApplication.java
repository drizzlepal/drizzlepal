package com.drizzlepal.domains.tag.infrastructure.controller;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/** @WebMvcTest 的测试配置，仅扫描 tag admin controller。 */
@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.tag.infrastructure.controller.admin")
@EnableAutoConfiguration
public class TestWebMvcApplication {

}
