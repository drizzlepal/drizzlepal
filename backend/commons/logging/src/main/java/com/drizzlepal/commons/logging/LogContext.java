package com.drizzlepal.commons.logging;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;

import org.slf4j.MDC;

import com.alibaba.fastjson2.JSON;

/** 日志上下文：基于 MDC 维护当前线程的追踪标识与接口元数据，供日志体系统一提取。 */
public class LogContext {

    /** 链路追踪 ID 上下文键 */
    public static final String TRACE_ID = LogContext.class.getSimpleName() + ".traceId";

    /**
     * 设置链路追踪 ID。
     *
     * @param traceId 链路追踪 ID
     */
    public static void setTraceId(String traceId) {
        MDC.put(TRACE_ID, traceId);
    }

    /**
     * 获取链路追踪 ID。
     *
     * @return 链路追踪 ID
     */
    public static Optional<String> getTraceId() {
        return Optional.ofNullable(MDC.get(TRACE_ID));
    }

    /** 远程客户端 IP 上下文键 */
    public static final String REMOTE_CLIENT_IP = LogContext.class.getSimpleName() + ".remoteClientIp";

    /**
     * 设置远程客户端 IP。
     *
     * @param ip 远程客户端 IP
     */
    public static void setRemoteClientIp(String ip) {
        MDC.put(REMOTE_CLIENT_IP, ip);
    }

    /**
     * 获取远程客户端 IP。
     *
     * @return 远程客户端 IP
     */
    public static Optional<String> getRemoteClientIp() {
        return Optional.ofNullable(MDC.get(REMOTE_CLIENT_IP));
    }

    /** 设备 ID 上下文键 */
    public static final String DEVICE_ID = LogContext.class.getSimpleName() + ".deviceId";

    /**
     * 设置设备 ID。
     *
     * @param deviceId 设备 ID
     */
    public static void setDeviceId(String deviceId) {
        MDC.put(DEVICE_ID, deviceId);
    }

    /**
     * 获取设备 ID。
     *
     * @return 设备 ID
     */
    public static Optional<String> getDeviceId() {
        return Optional.ofNullable(MDC.get(DEVICE_ID));
    }

    /** 域追踪描述上下文键 */
    public static final String DOMAIN_TRACE_DESC = LogContext.class.getSimpleName() + ".domainTraceDesc";

    /**
     * 设置域追踪描述。
     *
     * @param desc 域追踪描述
     */
    public static void setDomainTraceDesc(String desc) {
        MDC.put(DOMAIN_TRACE_DESC, desc);
    }

    /**
     * 获取域追踪描述。
     *
     * @return 域追踪描述
     */
    public static Optional<String> getDomainTraceDesc() {
        return Optional.ofNullable(MDC.get(DOMAIN_TRACE_DESC));
    }

    /** 域追踪参数上下文键 */
    public static final String DOMAIN_TRACE_PARAMS = LogContext.class.getSimpleName() + ".domainTraceParams";

    /**
     * 设置域追踪参数。
     *
     * @param params 域追踪参数
     */
    public static void setDomainTraceParams(Map<String, Object> params) {
        MDC.put(DOMAIN_TRACE_PARAMS, JSON.toJSONString(params));
    }

    /**
     * 获取域追踪参数。
     *
     * @return 域追踪参数
     */
    public static Optional<Map<String, Object>> getDomainTraceParams() {
        return Optional.ofNullable(MDC.get(DOMAIN_TRACE_PARAMS)).map(s -> JSON.parseObject(s, Map.class));
    }

    /**
     * 追踪结束时间 上下文键
     */
    public static final String TRACE_END_AT = LogContext.class.getSimpleName() + ".traceEndAt";

    /**
     * 追踪耗时 上下文键
     */
    public static final String TRACE_COST_MS = LogContext.class.getSimpleName() + ".traceCostMs";

    /**
     * 设置追踪发生时间
     * 
     * @param traceHappenedAt 追踪发生时间
     */
    public static void setTraceHappenedAt(long traceHappenedAt) {
        long endAt = System.currentTimeMillis();
        MDC.put(TRACE_END_AT, String.valueOf(endAt));
        MDC.put(TRACE_COST_MS, String.valueOf(endAt - traceHappenedAt));
    }

    /**
     * 获取追踪耗时
     * 
     * @return 追踪耗时
     */
    public static Optional<Long> getTraceCostMs() {
        return Optional.ofNullable(MDC.get(TRACE_COST_MS)).map(Long::valueOf);
    }

    /**
     * 获取追踪结束时间
     * 
     * @return 追踪结束时间
     */
    public static Optional<Long> getTraceEndAt() {
        return Optional.ofNullable(MDC.get(TRACE_END_AT)).map(Long::valueOf);
    }

    /** HTTP 状态码上下文键 */
    public static final String HTTP_STATUS = LogContext.class.getSimpleName() + ".httpStatus";

    /**
     * 设置 HTTP 状态码。
     *
     * @param status HTTP 状态码
     */
    public static void setHttpStatus(int status) {
        MDC.put(HTTP_STATUS, String.valueOf(status));
    }

    /**
     * 获取 HTTP 状态码。
     *
     * @return HTTP 状态码
     */
    public static Optional<Integer> getHttpStatus() {
        return Optional.ofNullable(MDC.get(HTTP_STATUS)).map(Integer::valueOf);
    }

    /** HTTP 路径上下文键 */
    public static final String HTTP_PATH = LogContext.class.getSimpleName() + ".httpPath";

    /**
     * 设置 HTTP 路径。
     *
     * @param path HTTP 路径
     */
    public static void setHttpPath(String path) {
        MDC.put(HTTP_PATH, path);
    }

    /**
     * 获取 HTTP 路径。
     *
     * @return HTTP 路径
     */
    public static Optional<String> getHttpPath() {
        return Optional.ofNullable(MDC.get(HTTP_PATH));
    }

    /** HTTP 方法上下文键 */
    public static final String HTTP_METHOD = LogContext.class.getSimpleName() + ".httpMethod";

    /**
     * 设置 HTTP 方法。
     *
     * @param method HTTP 方法
     */
    public static void setHttpMethod(String method) {
        MDC.put(HTTP_METHOD, method);
    }

    /**
     * 获取 HTTP 方法。
     *
     * @return HTTP 方法
     */
    public static Optional<String> getHttpMethod() {
        return Optional.ofNullable(MDC.get(HTTP_METHOD));
    }

    /** 接口编码上下文键 */
    public static final String INTERFACE_CODE = LogContext.class.getSimpleName() + ".interfaceCode";

    /**
     * 设置接口编码。
     *
     * @param longString 接口编码
     */
    public static void setInterfaceCode(String longString) {
        MDC.put(INTERFACE_CODE, longString);
    }

    /**
     * 获取接口编码。
     *
     * @return 接口编码
     */
    public static Optional<String> getInterfaceCode() {
        return Optional.ofNullable(MDC.get(INTERFACE_CODE));
    }

    /** 接口描述上下文键 */
    public static final String INTERFACE_DESC = LogContext.class.getSimpleName() + ".interfaceDesc";

    /**
     * 设置接口描述。
     *
     * @param summary 接口描述
     */
    public static void setInterfaceDesc(String summary) {
        MDC.put(INTERFACE_DESC, summary);
    }

    /**
     * 获取接口描述。
     *
     * @return 接口描述
     */
    public static Optional<String> getInterfaceDesc() {
        return Optional.ofNullable(MDC.get(INTERFACE_DESC));
    }

    /** 接口参数上下文键 */
    public static final String INTERFACE_PARAMS = LogContext.class.getSimpleName() + ".interfaceParams";

    /**
     * 设置接口参数。
     *
     * @param params 接口参数
     */
    public static void setInterfaceParams(Map<String, Object> params) {
        MDC.put(INTERFACE_PARAMS, JSON.toJSONString(params));
    }

    /** 接口参数最大长度 */
    private static final int MAX_LENGTH = 100;

    /**
     * 获取接口参数。
     *
     * @return 接口参数
     */
    public static Optional<Map<String, Object>> getInterfaceParams() {
        return Optional.ofNullable(MDC.get(INTERFACE_PARAMS)).map(s -> JSON.parseObject(s, Map.class))
                .map(LogContext::truncate);
    }

    /**
     * 截断json value
     * 
     * @param params json串
     * @return 处理后的 map
     */
    private static Map<String, Object> truncate(Map<String, Object> params) {
        params.replaceAll((key, value) -> {
            if (value instanceof String str && str.length() > MAX_LENGTH) {
                return str.substring(0, MAX_LENGTH) + "...";
            }
            // 如果value也是一个map
            if (value instanceof Map) {
                return truncate((Map<String, Object>) value);
            }
            return value;
        });
        return params;
    }

    /** RPC URI 上下文键 */
    public static final String RPC_URI = LogContext.class.getSimpleName() + ".rpcUri";

    /**
     * 设置 RPC URI。
     *
     * @param uri RPC URI
     */
    public static void setRpcUri(String uri) {
        MDC.put(RPC_URI, uri);
    }

    /**
     * 获取 RPC URI。
     *
     * @return RPC URI
     */
    public static Optional<String> getRpcUri() {
        return Optional.ofNullable(MDC.get(RPC_URI));
    }

    /** 请求头上下文键 */
    public static final String HEADER = LogContext.class.getSimpleName() + ".header";

    /**
     * 设置请求头。
     *
     * @param headers 请求头
     */
    public static void setHeaders(Map<String, Object> headers) {
        MDC.put(HEADER, JSON.toJSONString(headers));
    }

    /**
     * 获取请求头。
     *
     * @return 请求头
     */
    public static Optional<Map<String, Object>> getHeaders() {
        return Optional.ofNullable(MDC.get(HEADER)).map(s -> JSON.parseObject(s, Map.class));
    }

    /** 用户代理上下文键 */
    public static final String USER_AGENT = LogContext.class.getSimpleName() + ".userAgent";

    /**
     * 添加用户代理。
     *
     * @param userAgent 用户代理
     */
    public static void setUserAgent(String userAgent) {
        MDC.put(USER_AGENT, userAgent);
    }

    /**
     * 获取用户代理。
     *
     * @return 用户代理
     */
    public static Optional<String> getUserAgent() {
        return Optional.ofNullable(MDC.get(USER_AGENT));
    }

    /** 错误码上下文键 */
    public static final String ERROR_CODE = LogContext.class.getSimpleName() + ".errorCode";

    /**
     * 添加错误码。
     *
     * @param errorCode 错误码
     */
    public static void setErrorCode(String errorCode) {
        MDC.put(ERROR_CODE, errorCode);
    }

    /**
     * 获取错误码。
     *
     * @return 错误码
     */
    public static Optional<String> getErrorCode() {
        return Optional.ofNullable(MDC.get(ERROR_CODE));
    }

    /** 结果上下文键 */
    public static final String RESULT = LogContext.class.getSimpleName() + ".result";

    /**
     * 获取结果。
     *
     * @return 结果
     */
    public static Optional<String> getResult() {
        return Optional.ofNullable(MDC.get(RESULT));
    }

    /**
     * 添加结果。
     *
     * @param result 结果
     */
    public static void setResult(String result) {
        MDC.put(RESULT, result);
    }

    /** 用户 ID 上下文键 */
    public static final String USER_ID = LogContext.class.getSimpleName() + ".userId";

    /**
     * 获取用户 ID。
     *
     * @return 用户 ID
     */
    public static Optional<String> getUserId() {
        return Optional.ofNullable(MDC.get(USER_ID));
    }

    /**
     * 添加用户 ID。
     *
     * @param userId 用户 ID
     */
    public static void setUserId(String userId) {
        MDC.put(USER_ID, userId);
    }

    /** 审计事件类型上下文键。 */
    public static final String AUDIT_EVENT_TYPE = LogContext.class.getSimpleName() + ".auditEventType";

    /** 审计事件载荷上下文键（JSON 字符串）。 */
    public static final String AUDIT_PAYLOAD = LogContext.class.getSimpleName() + ".auditPayload";

    /**
     * 设置审计事件类型。
     *
     * @param eventType 事件类型
     */
    public static void setAuditEventType(String eventType) {
        MDC.put(AUDIT_EVENT_TYPE, eventType);
    }

    /**
     * 获取审计事件类型。
     *
     * @return 事件类型
     */
    public static Optional<String> getAuditEventType() {
        return Optional.ofNullable(MDC.get(AUDIT_EVENT_TYPE));
    }

    /**
     * 设置审计事件载荷（JSON 字符串）。
     *
     * @param payload 载荷 JSON
     */
    public static void setAuditPayload(String payload) {
        MDC.put(AUDIT_PAYLOAD, payload);
    }

    /**
     * 获取审计事件载荷（JSON 字符串）。
     *
     * @return 载荷 JSON
     */
    public static Optional<String> getAuditPayload() {
        return Optional.ofNullable(MDC.get(AUDIT_PAYLOAD));
    }

    /** 清除审计事件上下文（避免线程复用残留）。 */
    public static void clearAuditContext() {
        MDC.remove(AUDIT_EVENT_TYPE);
        MDC.remove(AUDIT_PAYLOAD);
    }

    /** 用户名上下文键 */
    public static final String USERNAME = LogContext.class.getSimpleName() + ".username";

    /**
     * 获取用户名。
     *
     * @return 用户名
     */
    public static Optional<String> getUsername() {
        return Optional.ofNullable(MDC.get(USERNAME));
    }

    /**
     * 添加用户名。
     *
     * @param username 用户名
     */
    public static void setUsername(String username) {
        MDC.put(USERNAME, username);
    }

    /** 网关标识上下文键 */
    public static final String GATEWAY_FALG = LogContext.class.getSimpleName() + ".gatewayFlag";

    /**
     * 添加网关标识。
     *
     * @param flag 网关标识
     */
    public static void setGatewayFlag(boolean flag) {
        MDC.put(GATEWAY_FALG, String.valueOf(flag));
    }

    /**
     * 获取网关标识。
     *
     * @return 网关标识
     */
    public static Optional<Boolean> getGatewayFlag() {
        return Optional
                .ofNullable(Optional.ofNullable(MDC.get(GATEWAY_FALG)).map(Boolean::valueOf).orElseGet(() -> false));
    }

    /** 时间戳上下文键。 */
    private static final String TIMESTAMP = LogContext.class.getSimpleName() + ".timestamp";

    /**
     * 获取当前 MDC 上下文的全部键值对，并写入本次调用的时间戳。
     *
     * @return 当前 MDC 上下文的全部键值对
     */
    public static Map<String, String> getAll() {
        MDC.put(TIMESTAMP, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS")));
        return MDC.getCopyOfContextMap();
    }

    /**
     * 将父线程的日志上下文扩展到当前线程。
     *
     * @param parentLogContext 父线程的日志上下文映射，为 {@code null} 时不做任何操作
     */
    public static void threadExtends(Map<String, String> parentLogContext) {
        if (parentLogContext == null) {
            return;
        }
        MDC.setContextMap(parentLogContext);
    }

    /**
     * 清除当前线程的日志上下文。
     */
    public static void clear() {
        MDC.clear();
    }

}
