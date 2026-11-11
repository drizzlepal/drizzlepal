package com.drizzlepal.commons.logging;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import com.drizzlepal.commons.logging.sink.RuntimeLogCollectorAppender;
import com.drizzlepal.domains.audit.application.dto.RuntimeLogAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;

/**
 * 审计域运行日志缓冲自动装配：仅在 {@link AuditIngestAppService} Bean 存在时初始化，
 * 把 Commons 的运行日志采集 Appender 桥接为审计有界缓冲入参，随域内调度器批量落库。
 * 无审计域的服务（如 gateway）类路径中不存在 {@link AuditIngestAppService}，自动跳过。
 */
@Configuration
@ConditionalOnClass(AuditIngestAppService.class)
public class AuditRuntimeLogAutoConfiguration {

    /**
     * 运行日志缓冲：仅在审计域的 {@link AuditIngestAppService} 存在时初始化，把采集 Appender 的
     * {@link RuntimeLog} 桥接为审计有界缓冲入参，随域内调度器批量落库。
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
     * 运行日志采集挂载器（应用-缓冲桥接）：仅在审计域的运行日志缓冲存在时初始化，把
     * {@link RuntimeLogCollectorAppender} 程序化挂到 root logger，只捕 WARN/ERROR 并入缓冲。
     *
     * @param buffer      采集缓冲
     * @param environment 运行环境（取 spring.application.name）
     * @return 挂载器
     */
    @Bean
    @ConditionalOnBean(AuditIngestAppService.class)
    @ConditionalOnMissingBean
    public RuntimeLogCollectorMountInfraConfig runtimeLogCollectorMount(RuntimeLogBuffer buffer,
            Environment environment) {
        return new RuntimeLogCollectorMountInfraConfig(buffer,
                environment.getProperty("spring.application.name", "drizzlepal"));
    }
}
