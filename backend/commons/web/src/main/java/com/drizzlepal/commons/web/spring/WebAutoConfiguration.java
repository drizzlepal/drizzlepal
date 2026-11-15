package com.drizzlepal.commons.web.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;

import com.drizzlepal.commons.web.ServletCurrentAccessTokenProvider;
import com.drizzlepal.commons.web.TraceIdFilter;
import com.drizzlepal.commons.web.DeviceIdFilter;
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
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public DeviceIdFilter deviceIdFilter() {
        return new DeviceIdFilter();
    }

    @Bean
    public ServletCurrentAccessTokenProvider servletCurrentAccessTokenProvider() {
        return new ServletCurrentAccessTokenProvider();
    }

    @Bean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }

    /**
     * {@link com.drizzlepal.domains.common.domain.exception.ErrorResponse} 仅暴露
     * {@code code()}/{@code type()} 等非 {@code getXxx()} 风格访问器，默认 Jackson
     * 发现不到属性导致全局异常处理器响应体序列化失败（No acceptable representation，
     * 进而返回 500 而非应有的 403）。此处按字段可见性开启序列化，使认证失败等
     * 异常能正确返回 403，供前端 {@code isAuthError()} 识别。
     */
    @Bean
    Jackson2ObjectMapperBuilderCustomizer errorResponseFieldVisibility() {
        return builder -> builder.visibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
    }

}
