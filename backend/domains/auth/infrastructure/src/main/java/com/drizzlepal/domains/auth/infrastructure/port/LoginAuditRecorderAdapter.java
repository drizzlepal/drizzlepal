package com.drizzlepal.domains.auth.infrastructure.port;

import java.time.LocalDateTime;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.domains.audit.api.AuditLogRpcApi;
import com.drizzlepal.domains.audit.api.command.LoginAuditRpcApiCommand;
import com.drizzlepal.domains.auth.application.model.AuthLoginAuditEventAppModel;
import com.drizzlepal.domains.auth.application.port.LoginAuditRecorderAppPort;

/**
 * 认证审计上报适配器：包装 audit 域的 {@link AuditLogRpcApi} 门面（单体为本地 bean， 微服务 profile
 * 下经 AuthDubboReferenceConfig 提供）；门面不可用时降级本地日志。
 */
@Component
public class LoginAuditRecorderAdapter implements LoginAuditRecorderAppPort {

    private final ObjectProvider<AuditLogRpcApi> auditLogApiServiceProvider;

    /**
     * 构造认证审计上报适配器。
     *
     * @param auditLogApiServiceProvider audit 域审计门面提供者（可缺省）
     */
    public LoginAuditRecorderAdapter(ObjectProvider<AuditLogRpcApi> auditLogApiServiceProvider) {
        this.auditLogApiServiceProvider = auditLogApiServiceProvider;
    }

    @Override
    public void record(AuthLoginAuditEventAppModel event) {
        try {
            AuditLogRpcApi auditLogApiService = auditLogApiServiceProvider.getIfAvailable();
            if (auditLogApiService == null) {
                return;
            }
            auditLogApiService.recordLoginAudit(new LoginAuditRpcApiCommand(TraceId.get(), LocalDateTime.now().toString(),
                    event.eventType(), event.identifier(), event.userId(), event.username(), event.sessionId(),
                    event.terminal(), event.deviceId(), event.clientIp(), event.userAgent(), event.failReason()));
        } catch (RuntimeException exception) {
            LogUtils.warn("认证审计事件上报失败 eventType={} reason={}", event.eventType(), exception.getMessage());
        }
    }

}
