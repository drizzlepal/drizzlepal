package com.drizzlepal.domains.audit.api.command;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

import lombok.Data;

/**
 * 系统日志 RPC API 命令
 */
@Data
public class SystemLogRpcApiCommand implements RpcApiCommand {

    /**
     * 日志发生时间
     */
    LocalDateTime occurredAt;

    /**
     * 日志级别（INFO/WARN/ERROR 等）
     */
    String level;

    /**
     * 链路追踪 ID
     */
    String traceId;

    /**
     * 产生日志的服务名
     */
    String service;

    /**
     * 日志记录器名
     */
    String logger;

    /**
     * 产生日志的线程名
     */
    String thread;

    /**
     * 日志消息内容
     */
    String message;

    /**
     * 异常堆栈信息（无异常时为空）
     */
    String exception;

    /**
     * 设备 ID
     */
    String deviceId;
}
