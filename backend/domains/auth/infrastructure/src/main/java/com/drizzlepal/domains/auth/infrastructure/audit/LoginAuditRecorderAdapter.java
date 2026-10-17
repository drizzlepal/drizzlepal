package com.drizzlepal.domains.auth.infrastructure.audit;

import java.time.LocalDateTime;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.domains.audit.api.command.ApiLoginAuditCommand;
import com.drizzlepal.domains.audit.api.service.AuditLogApiService;
import com.drizzlepal.domains.auth.application.model.AuthLoginAuditEvent;
import com.drizzlepal.domains.auth.application.port.LoginAuditRecorder;

/**
 * 认证审计上报适配器：包装 audit 域的 {@link AuditLogApiService} 门面（单体为本地 bean，
 * 微服务 profile 下经 AuthDubboReferenceConfig 提供）；门面不可用时降级本地日志。
 */
@Component
public class LoginAuditRecorderAdapter implements LoginAuditRecorder {

    private final ObjectProvider<AuditLogApiService> auditLogApiServiceProvider;

    /**
     * 构造认证审计上报适配器。
     *
     * @param auditLogApiServiceProvider
     *        audit 域审计门面提供者（可缺省）
     */
    public LoginAuditRecorderAdapter(ObjectProvider<AuditLogApiService> auditLogApiServiceProvider) {
        this.auditLogApiServiceProvider = auditLogApiServiceProvider;
    }

    @Override
    public void record(AuthLoginAuditEvent event) {
        try {
            AuditLogApiService auditLogApiService = auditLogApiServiceProvider.getIfAvailable();
            if (auditLogApiService == null) {
                return;
            }
            auditLogApiService.recordLoginAudit(new ApiLoginAuditCommand(TraceId.get(),
                    LocalDateTime.now().toString(), event.eventType(), event.identifier(), event.userId(),
                    event.username(), event.sessionId(), event.terminal(), event.deviceId(), event.clientIp(),
                    event.userAgent(), event.failReason()));
        } catch (RuntimeException exception) {
            LogUtils.warn("认证审计事件上报失败 eventType={} reason={}", event.eventType(), exception.getMessage());
        }
    }

}
