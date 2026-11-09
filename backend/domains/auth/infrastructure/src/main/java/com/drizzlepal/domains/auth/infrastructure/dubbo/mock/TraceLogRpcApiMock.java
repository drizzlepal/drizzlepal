package com.drizzlepal.domains.auth.infrastructure.dubbo.mock;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.audit.api.LogRpcApi;
import com.drizzlepal.domains.audit.api.command.AuditLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.SystemLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.TraceLogRpcApiCommand;
import com.drizzlepal.domains.common.infrastructure.dubbo.RpcApiMock;

/**
 * auth 域消费 audit 服务的降级 Mock：审计服务不可用时丢弃认证审计事件（仅日志记录），不阻塞登录主流程。
 *
 * <p>
 * 审计采集天然「无关紧要」：接口契约本身保证调用方失败不抛异常，Mock 空实现与该语义一致。 由 Dubbo 反射创建（非 Spring Bean），仅在
 * RPC 层失败时被调用；必须打 warn 日志。
 * </p>
 */
public class TraceLogRpcApiMock implements LogRpcApi, RpcApiMock {

    /**
     * 认证审计事件
     */
    @Override
    public void recordAuditLog(AuditLogRpcApiCommand command) {
        LogUtils.warn("audit 服务不可用,降级丢弃认证审计事件: {}", LogUtils.toJson(command));
    }

    /**
     * 链路审计事件
     */
    @Override
    public void recordTraceLog(TraceLogRpcApiCommand command) {
        LogUtils.warn("audit 服务不可用,降级丢弃认证审计事件: {}", LogUtils.toJson(command));
    }

    /**
     * 系统审计事件
     */
    @Override
    public void recordSystemLog(SystemLogRpcApiCommand command) {
        LogUtils.warn("audit 服务不可用,降级丢弃认证审计事件: {}", LogUtils.toJson(command));
    }

}
