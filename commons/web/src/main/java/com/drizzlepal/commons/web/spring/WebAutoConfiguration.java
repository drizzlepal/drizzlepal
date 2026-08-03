package com.drizzlepal.commons.web.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import com.drizzlepal.commons.security.AuthorizationHeaderProvider;
import com.drizzlepal.commons.web.ServletCurrentAccessTokenProvider;
import com.drizzlepal.commons.web.TraceIdFilter;
import com.drizzlepal.commons.web.exception.GlobalExceptionHandler;

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class WebAutoConfiguration {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public TraceIdFilter traceIdFilter() {
        return new TraceIdFilter();
    }

    @Bean
    public ServletCurrentAccessTokenProvider servletCurrentAccessTokenProvider() {
        return new ServletCurrentAccessTokenProvider();
    }

    @Bean
    public AuthorizationHeaderProvider servletAuthorizationHeaderProvider(
            ServletCurrentAccessTokenProvider servletCurrentAccessTokenProvider) {
        return servletCurrentAccessTokenProvider;
    }

    @Bean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }

}
