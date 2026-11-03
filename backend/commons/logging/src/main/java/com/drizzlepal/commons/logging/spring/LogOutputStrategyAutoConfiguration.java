package com.drizzlepal.commons.logging.spring;

import java.util.List;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import com.drizzlepal.commons.logging.AuditRecordPolicyChecker;
import com.drizzlepal.commons.logging.LogOutputStrategy;

/**
 * 日志输出策略的 Spring Boot 自动装配：发现容器中的 {@link LogOutputStrategy} Bean 并批量注册，
 * 并注册操作审计记录策略检查器，供各业务域复用。
 */
@AutoConfiguration
@ConditionalOnClass(LogOutputStrategy.class)
public class LogOutputStrategyAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public LogOutputStrategyBeanRegistrar logOutputStrategyBeanRegistrar(List<LogOutputStrategy> strategies) {
        return new LogOutputStrategyBeanRegistrar(strategies);
    }

    /**
     * 操作审计记录策略检查器（由 {@link AuditLog} 注解属性 {@code recordPolicy} 驱动，通用能力）。
     * 各业务域的审计切面可注入此 Bean，根据注解声明的 {@link AuditRecordPolicy} 判断是否记录操作审计日志，
     * 支持站长大屏等高频轮询接口的 NEVER / RATE_LIMIT 策略，微服务场景下各领域共享。
     *
     * @return 策略检查器单例
     */
    @Bean
    @ConditionalOnMissingBean
    public AuditRecordPolicyChecker auditRecordPolicyChecker() {
        return new AuditRecordPolicyChecker();
    }
}
