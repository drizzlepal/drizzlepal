package com.drizzlepal.commons.logging;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.logging.sink.AuditLogOutputStrategy;
import com.drizzlepal.commons.logging.sink.LogAspect;
import com.drizzlepal.commons.logging.sink.LogOutputStrategy;
import com.drizzlepal.commons.logging.sink.RecordPolicy;
import com.drizzlepal.commons.logging.sink.RecordPolicyChecker;
import com.drizzlepal.domains.audit.api.LogRpcApi;
import com.drizzlepal.domains.audit.application.dto.RuntimeLogAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;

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

    /**
     * 运行日志缓冲：仅在审计域的 {@link AuditIngestAppService} 存在时初始化，把采集 Appender 的
     * {@link RuntimeLog} 桥接为审计有界缓冲入参，随域内调度器批量落库；无审计域的服务不初始化，避免
     * 运行日志事件被静默吞掉。
     *
     * @param auditIngestService 审计采集应用服务
     * @return 运行日志缓冲
     */
    @Bean
    @ConditionalOnBean(AuditIngestAppService.class)
    public RuntimeLogBuffer runtimeLogBuffer(AuditIngestAppService auditIngestService) {
        return runtimeLog -> auditIngestService.enqueueRuntime(new RuntimeLogAppDto(runtimeLog.getOccurredAt(),
                runtimeLog.getLevel(), runtimeLog.getTraceId(), runtimeLog.getService(), runtimeLog.getLogger(),
                runtimeLog.getThread(), runtimeLog.getMessage(), runtimeLog.getException(),
                runtimeLog.getDeviceId()));
    }

    /**
     * 运行日志采集挂载器（应用-缓冲桥接）：仅在审计域的运行日志缓冲存在时初始化，把 {@link RuntimeLogCollectorAppender}
     * 程序化挂到 root logger，只捕 WARN/ERROR 并入缓冲。
     *
     * @param buffer      采集缓冲
     * @param environment 运行环境（取 spring.application.name）
     * @return 挂载器
     */
    @Bean
    @ConditionalOnBean(AuditIngestAppService.class)
    public RuntimeLogCollectorMountInfraConfig runtimeLogCollectorMount(RuntimeLogBuffer buffer,
            Environment environment) {
        return new RuntimeLogCollectorMountInfraConfig(buffer,
                environment.getProperty("spring.application.name", "drizzlepal"));
    }

    @Bean
    @ConditionalOnMissingBean
    public LogAspect logAspect(RecordPolicyChecker recordPolicyChecker) {
        return new LogAspect(recordPolicyChecker);
    }
}
