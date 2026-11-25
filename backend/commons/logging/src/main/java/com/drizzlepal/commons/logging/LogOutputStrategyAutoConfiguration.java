package com.drizzlepal.commons.logging;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.logging.sink.AuditLogOutputStrategy;
import com.drizzlepal.commons.logging.sink.LogAspect;
import com.drizzlepal.commons.logging.sink.LogOutputStrategy;
import com.drizzlepal.commons.logging.sink.RecordPolicy;
import com.drizzlepal.commons.logging.sink.RecordPolicyChecker;
import com.drizzlepal.domains.audit.api.LogRpcApi;

/**
 * 日志输出策略的 Spring Boot 自动装配：发现容器中的 {@link LogOutputStrategy} Bean 并批量注册，
 * 并注册操作审计记录策略检查器，供各业务域复用。
 */
@AutoConfiguration
@ConditionalOnClass(LogOutputStrategy.class)
public class LogOutputStrategyAutoConfiguration {

    /**
     * 审计日志输出策略：依赖跨域 {@link LogRpcApi} Bean；无审计域的服务（如 gateway）自动跳过。
     *
     * @param model     审计模型标识（spring.application.name）
     * @param logRpcApi 跨域审计门面
     * @return 审计日志输出策略
     */
    @Bean
    @ConditionalOnBean(LogRpcApi.class)
    public AuditLogOutputStrategy auditLogOutputStrategy(
            @Value("${spring.application.name:UNKNOW_APPLICATION}") String model, LogRpcApi logRpcApi) {
        return new AuditLogOutputStrategy(model, logRpcApi);
    }

    @Bean
    @ConditionalOnMissingBean
    public LogOutputStrategyBeanRegistrar logOutputStrategyBeanRegistrar(List<LogOutputStrategy> strategies) {
        return new LogOutputStrategyBeanRegistrar(strategies);
    }

    /**
     * 操作审计记录策略检查器（由 {@link TraceLog} 注解属性 {@code recordPolicy} 驱动，通用能力）。
     * 各业务域的审计切面可注入此 Bean，根据注解声明的 {@link RecordPolicy} 判断是否记录操作审计日志，
     * 支持站长大屏等高频轮询接口的 NEVER / RATE_LIMIT 策略，微服务场景下各领域共享。
     *
     * @return 策略检查器单例
     */
    @Bean
    @ConditionalOnMissingBean
    public RecordPolicyChecker auditRecordPolicyChecker() {
        return new RecordPolicyChecker();
    }

    @Bean
    @ConditionalOnMissingBean
    public LogAspect logAspect(RecordPolicyChecker recordPolicyChecker,
            @Value("${drizzlepal.logging.trace.skip-read-method:true}") boolean skipReadMethodTrace) {
        return new LogAspect(recordPolicyChecker, skipReadMethodTrace);
    }
}
