package com.drizzlepal.domains.auth.infrastructure.dubbo.mock;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.audit.api.TraceLogRpcApi;
import com.drizzlepal.domains.audit.api.command.LoginAuditRpcApiCommand;
import com.drizzlepal.domains.common.infrastructure.dubbo.RpcApiMock;

/**
 * auth 域消费 audit 服务的降级 Mock：审计服务不可用时丢弃认证审计事件（仅日志记录），不阻塞登录主流程。
 *
 * <p>
 * 审计采集天然「无关紧要」：接口契约本身保证调用方失败不抛异常，Mock 空实现与该语义一致。
 * 由 Dubbo 反射创建（非 Spring Bean），仅在 RPC 层失败时被调用；必须打 warn 日志。
 * </p>
 */
public class TraceLogRpcApiMock implements TraceLogRpcApi, RpcApiMock {

    @Override
    public void recordLoginAudit(LoginAuditRpcApiCommand command) {
        LogUtils.warn("audit 服务不可用,降级丢弃认证审计事件: eventType={} userId={}", command.getEventType(),
                command.getUserId());
    }

}
