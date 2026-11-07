package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.time.LocalDateTime;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.domains.audit.api.TraceLogRpcApi;
import com.drizzlepal.domains.audit.api.command.LoginAuditRpcApiCommand;
import com.drizzlepal.domains.auth.application.model.AuthLoginAuditEventAppModel;
import com.drizzlepal.domains.auth.application.port.LoginAuditRecorderAppPort;

/**
 * 认证审计上报适配器：包装 audit 域的 {@link TraceLogRpcApi} 门面（单体为本地 bean， 微服务 profile 下经
 * AuthDubboInfraConfig 提供）；门面不可用时降级本地日志。
 */
@Component
public class LoginAuditRecorderInfraPort implements LoginAuditRecorderAppPort, InfrastructurePort {

    /** audit 域审计门面提供者（可缺省，不可用时降级本地日志）。 */
    private final ObjectProvider<TraceLogRpcApi> traceLogApiServiceProvider;

    /**
     * 构造认证审计上报适配器。
     *
     * @param traceLogApiServiceProvider audit 域审计门面提供者（可缺省）
     */
    public LoginAuditRecorderInfraPort(ObjectProvider<TraceLogRpcApi> traceLogApiServiceProvider) {
        this.traceLogApiServiceProvider = traceLogApiServiceProvider;
    }

    @Override
    public void record(AuthLoginAuditEventAppModel event) {
        try {
            TraceLogRpcApi traceLogApiService = traceLogApiServiceProvider.getIfAvailable();
            if (traceLogApiService == null) {
                return;
            }
            traceLogApiService.recordLoginAudit(
                    new LoginAuditRpcApiCommand(TraceId.get(), LocalDateTime.now().toString(), event.getEventType(),
                            event.getIdentifier(), event.getUserId(), event.getUsername(), event.getSessionId(), event.getTerminal(),
                            event.getDeviceId(), event.getClientIp(), event.getUserAgent(), event.getFailReason()));
        } catch (RuntimeException exception) {
            LogUtils.warn("认证审计事件上报失败 eventType={} reason={}", event.getEventType(), exception.getMessage());
        }
    }

}
