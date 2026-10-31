package com.drizzlepal.domains.risk.infrastructure.controller;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;

/**
 * @WebMvcTest Web 层测试配置：只扫描控制器包，并通过 {@link TypeExcludeFilter} 让
 *             @WebMvcTest(controllers = ...) 只注册被测控制器（Spring Boot 惯例）。
 */
@SpringBootConfiguration
@ComponentScan(basePackages = { "com.drizzlepal.domains.risk.infrastructure.controller",
        "com.drizzlepal.domains.risk.infrastructure.controller.admin" }, excludeFilters = {
                @Filter(type = FilterType.CUSTOM, classes = TypeExcludeFilter.class) })
@EnableAutoConfiguration
public class TestWebMvcApplication {

}
