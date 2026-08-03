package com.drizzlepal.commons.filter.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import com.drizzlepal.commons.filter.web.TraceIdFilter;

import jakarta.servlet.Filter;

/**
 * 公共 Servlet 过滤器自动装配：在 Web 环境下注册 traceId 过滤器。
 */
@AutoConfiguration
@ConditionalOnClass(Filter.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class WebFilterAutoConfiguration {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public TraceIdFilter traceIdFilter() {
        return new TraceIdFilter();
    }

}
