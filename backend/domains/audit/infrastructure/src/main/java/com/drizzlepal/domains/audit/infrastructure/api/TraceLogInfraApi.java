package com.drizzlepal.domains.audit.infrastructure.api;

import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import java.time.LocalDateTime;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.domains.audit.api.TraceLogRpcApi;
import com.drizzlepal.domains.audit.api.command.LoginAuditRpcApiCommand;
import com.drizzlepal.domains.audit.application.dto.LoginAuditAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;

/**
 * audit 域跨域审计门面实现：认证事件转应用入参后进入有界缓冲，由域内调度器批量落库。
 */
@Component
@DubboService
public class TraceLogInfraApi implements TraceLogRpcApi, InfrastructureApi {

    /**
     * 审计采集应用服务
     */
    private final AuditIngestAppService ingestService;

    /**
     * 构造跨域审计门面实现。
     *
     * @param ingestService 审计采集应用服务
     */
    public TraceLogInfraApi(AuditIngestAppService ingestService) {
        this.ingestService = ingestService;
    }

    @Override
    @TraceLog
    public void recordLoginAudit(LoginAuditRpcApiCommand command) {
        // 采集契约：绝不向业务域抛异常，缓冲满丢弃计数即可
        try {
            ingestService.enqueueLogin(new LoginAuditAppDto(command.getTraceId(), parseOccurredAt(command),
                    command.getEventType(), command.getIdentifier(), command.getUserId(), command.getUsername(),
                    command.getSessionId(), command.getTerminal(), command.getDeviceId(), command.getClientIp(),
                    command.getUserAgent(), command.getFailReason()));
        } catch (RuntimeException exception) {
            LogUtils.warn("记录认证审计事件失败 eventType={} reason={}", command.getEventType(), exception.getMessage());
        }
    }

    private LocalDateTime parseOccurredAt(LoginAuditRpcApiCommand command) {
        String occurredAt = command.getOccurredAt();
        return occurredAt == null || occurredAt.isBlank() ? LocalDateTime.now() : LocalDateTime.parse(occurredAt);
    }
}
