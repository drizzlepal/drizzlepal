package com.drizzlepal.commons.logging.spring;

import java.util.List;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import com.drizzlepal.commons.logging.LogOutputStrategy;

/**
 * 日志输出策略的 Spring Boot 自动装配：发现容器中的 {@link LogOutputStrategy} Bean 并批量注册。
 */
@AutoConfiguration
@ConditionalOnClass(LogOutputStrategy.class)
public class LogOutputStrategyAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public LogOutputStrategyBeanRegistrar logOutputStrategyBeanRegistrar(List<LogOutputStrategy> strategies) {
        return new LogOutputStrategyBeanRegistrar(strategies);
    }

}
