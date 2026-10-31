package com.drizzlepal.commons.web;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.MDC;

/**
 * 前端设备指纹过滤器：读取请求头 {@code X-Device-Id} 并绑定到 MDC 键 {@code deviceId}， 供日志 Appender
 * 输出与审计采集读取，请求结束后在 {@code finally} 中清理。
 *
 * <p>
 * 与 {@link TraceIdFilter} 并行，两者互不依赖，各自 {@code finally} 清理各自的 MDC 键。
 * </p>
 */
public class DeviceIdFilter implements Filter {

    /** 前端浏览器指纹请求头名称。 */
    private static final String DEVICE_ID_HEADER = "X-Device-Id";

    /** MDC 中的键名，日志 pattern 中通过 {@code %X{deviceId}} 引用。 */
    private static final String MDC_KEY = "deviceId";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String incoming = null;
        if (request instanceof HttpServletRequest httpRequest) {
            incoming = httpRequest.getHeader(DEVICE_ID_HEADER);
        }
        if (incoming != null && !incoming.isBlank()) {
            MDC.put("deviceId", incoming);
        }
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove("deviceId");
        }
    }
}
