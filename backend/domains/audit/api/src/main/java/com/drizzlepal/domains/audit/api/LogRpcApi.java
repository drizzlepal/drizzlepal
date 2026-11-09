package com.drizzlepal.domains.audit.api;

import com.drizzlepal.domains.audit.api.command.AuditLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.SystemLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.TraceLogRpcApiCommand;
import com.drizzlepal.domains.common.api.RpcApi;

/**
 * 日志接口
 */
public interface LogRpcApi extends RpcApi {

    /**
     * 记录审计日志
     *
     * @param command 日志命令
     */
    void recordAuditLog(AuditLogRpcApiCommand command);

    /**
     * 记录跟踪日志
     *
     * @param command 日志命令
     */
    void recordTraceLog(TraceLogRpcApiCommand command);

    /**
     * 记录系统日志
     *
     * @param command 日志命令
     */
    void recordSystemLog(SystemLogRpcApiCommand command);

}
