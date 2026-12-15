package com.drizzlepal.domains.audit.infrastructure.api;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.logging.sink.RecordPolicy;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.audit.api.LogRpcApi;
import com.drizzlepal.domains.audit.api.command.AuditLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.SystemLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.TraceLogRpcApiCommand;
import com.drizzlepal.domains.audit.application.dto.AuditAppDto;
import com.drizzlepal.domains.audit.application.dto.OperationAuditAppDto;
import com.drizzlepal.domains.audit.application.dto.RuntimeLogAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import java.time.LocalDateTime;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

/**
 * audit 域跨域审计门面实现：认证事件转应用入参后进入有界缓冲，由域内调度器批量落库。
 */
@Component
@DubboService
public class TraceLogInfraApi implements LogRpcApi, InfrastructureApi {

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

    /**
     * 记录认证审计事件。
     *
     * @param command 认证审计事件命令
     */
    @Override
    @TraceLog(recordPolicy = RecordPolicy.NEVER)
    @RequirePermission("api.admin.audit.log")
    public void recordAuditLog(AuditLogRpcApiCommand command) {
        // 采集契约：绝不向业务域抛异常，缓冲满丢弃计数即可
        try {
            ingestService.enqueueAudit(new AuditAppDto(command.getTraceId(), parseOccurredAt(command),
                    command.getEventType(), command.getIdentifier(), command.getUserId(), command.getUsername(),
                    command.getSessionId(), command.getTerminal(), command.getDeviceId(), command.getClientIp(),
                    command.getUserAgent(), command.getDetail(), command.getResourceId(), command.getResult(),
                    command.getDetail()));
        } catch (Exception exception) {
            LogUtils.warn("记录认证审计事件失败 eventType={} reason={}", command.getEventType(), exception.getMessage());
        }
    }

    /**
     * 解析事件发生时间。
     *
     * @param command 认证审计事件命令
     * @return 发生时间
     */
    private LocalDateTime parseOccurredAt(AuditLogRpcApiCommand command) {
        String occurredAt = command.getOccurredAt();
        return occurredAt == null || occurredAt.isBlank() ? LocalDateTime.now() : LocalDateTime.parse(occurredAt);
    }

    /**
     * 记录操作审计事件。
     *
     * @param command 操作审计事件命令
     */
    @Override
    @TraceLog(recordPolicy = RecordPolicy.NEVER)
    @RequirePermission("api.admin.audit.log")
    public void recordTraceLog(TraceLogRpcApiCommand command) {
        try {
            ingestService.enqueueOperation(
                    new OperationAuditAppDto(command.getTraceId(), command.getOccurredAt(), command.getUserId(),
                            command.getUsername(), command.getModule(), command.getAction(), command.getMethod(),
                            command.getPath(), command.getParamsDigest(), command.getResult(), command.getErrorCode(),
                            command.getClientIp(), command.getUserAgent(), command.getDeviceId(), command.getCostMs()));
        } catch (Exception exception) {
            LogUtils.warn("记录操作事件失败 eventType={} reason={}", LogUtils.toJson(command), exception.getMessage());
        }
    }

    /**
     * 记录运行审计事件。
     *
     * @param command 运行审计事件命令
     */
    @Override
    @TraceLog(recordPolicy = RecordPolicy.NEVER)
    @RequirePermission("api.admin.audit.log")
    public void recordSystemLog(SystemLogRpcApiCommand command) {
        try {
            ingestService.enqueueRuntime(new RuntimeLogAppDto(command.getOccurredAt(), command.getLevel(),
                    command.getTraceId(), command.getService(), command.getLogger(), command.getThread(),
                    command.getMessage(), command.getException(), command.getDeviceId()));
        } catch (Exception exception) {
            LogUtils.warn("记录运行事件失败 eventType={} reason={}", LogUtils.toJson(command), exception.getMessage());
        }
    }

}
