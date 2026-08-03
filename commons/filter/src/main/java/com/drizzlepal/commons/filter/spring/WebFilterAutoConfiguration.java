package com.drizzlepal.commons.filter.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import com.drizzlepal.commons.filter.web.AuthorizationHeaderFilter;
import com.drizzlepal.commons.filter.web.TraceIdFilter;

import jakarta.servlet.Filter;

/**
 * 公共 Servlet 过滤器自动装配：在 Web 环境下注册 traceId 与 Authorization 上下文过滤器。
 */
@AutoConfiguration
@ConditionalOnClass(Filter.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class WebFilterAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(TraceIdFilter.class)
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public TraceIdFilter traceIdFilter() {
        return new TraceIdFilter();
    }

    @Bean
    @ConditionalOnMissingBean(AuthorizationHeaderFilter.class)
    @Order(Ordered.HIGHEST_PRECEDENCE + 1)
    public AuthorizationHeaderFilter authorizationHeaderFilter() {
        return new AuthorizationHeaderFilter();
    }

}
