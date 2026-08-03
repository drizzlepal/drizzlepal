package com.drizzlepal.domains.tag.infrastructure;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;

@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.tag.infrastructure", excludeFilters = {
        @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = com.drizzlepal.domains.tag.infrastructure.controller.TestWebMvcApplication.class),
        @Filter(type = FilterType.REGEX,
                pattern = "com\\.drizzlepal\\.domains\\.tag\\.infrastructure\\.config\\.SpringDocLogPrintTest.*") })
@EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
        org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class, })
public class TestTagInfrastructureApplication {

}
