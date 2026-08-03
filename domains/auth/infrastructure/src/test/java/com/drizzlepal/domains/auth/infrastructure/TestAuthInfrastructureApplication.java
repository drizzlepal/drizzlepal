package com.drizzlepal.domains.auth.infrastructure;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;

/**
 * @SpringBootTest 集成测试的配置，启用全部自动配置（排除 Dubbo）， 通过 @ComponentScan 发现
 *                 infrastructure 下所有 bean（controller、persistence 等）。
 */
@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.auth.infrastructure", excludeFilters = {
        @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = com.drizzlepal.domains.auth.infrastructure.controller.TestWebMvcApplication.class),
        @Filter(type = FilterType.REGEX,
                pattern = "com\\.drizzlepal\\.domains\\.auth\\.infrastructure\\.config\\.SpringDocLogPrintTest.*") })
@EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class, })
public class TestAuthInfrastructureApplication {

}
