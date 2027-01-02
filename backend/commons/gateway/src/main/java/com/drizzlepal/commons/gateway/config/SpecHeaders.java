package com.drizzlepal.commons.gateway.config;

import com.drizzlepal.commons.logging.TraceId;

/**
 * 规范请求头常量：网关与业务域之间约定的透传与提取请求头名称。
 */
public class SpecHeaders {

    /** 设备标识请求头。 */
    public static final String DEVICE_ID = "X-Device-Id";

    /** 浏览器指纹请求头（前端透传的统一设备标识）。 */
    public static final String DEVICE_FINGERPRINT = "X-Device-Fingerprint";

    /** 浏览器 UA 请求头。 */
    public static final String USER_AGENT = "User-Agent";

    /** 客户端 IP 请求头（X-Forwarded-For 首个地址）。 */
    public static final String CLIENT_IP = "X-Forwarded-For";

    /** 链路追踪 ID 请求头（复用 commons/logging 的约定）。 */
    public static final String TRACE_ID = TraceId.HTTP_HEADER;

}
