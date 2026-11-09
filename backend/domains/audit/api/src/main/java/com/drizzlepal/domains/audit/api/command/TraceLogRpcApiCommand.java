package com.drizzlepal.domains.audit.api.command;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 链路追踪日志 RPC API 命令
 */
@Data
@AllArgsConstructor
public class TraceLogRpcApiCommand implements RpcApiCommand {

    /**
     * 链路追踪 ID
     */
    String traceId;

    /**
     * 操作发生时间
     */
    LocalDateTime occurredAt;

    /**
     * 操作用户 ID
     */
    String userId;

    /**
     * 操作用户名
     */
    String username;

    /**
     * 操作所属模块
     */
    String module;

    /**
     * 操作动作（如创建/更新/删除）
     */
    String action;

    /**
     * 请求 HTTP 方法
     */
    String method;

    /**
     * 请求路径
     */
    String path;

    /**
     * 请求参数脱敏摘要
     */
    String paramsDigest;

    /**
     * 操作结果描述
     */
    String result;

    /**
     * 错误码（成功时为空）
     */
    String errorCode;

    /**
     * 客户端 IP 地址
     */
    String clientIp;

    /**
     * 用户代理字符串
     */
    String userAgent;

    /**
     * 设备 ID
     */
    String deviceId;

    /**
     * 操作耗时（毫秒）
     */
    int costMs;

}
