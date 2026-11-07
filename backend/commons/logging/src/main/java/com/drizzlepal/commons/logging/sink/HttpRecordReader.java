package com.drizzlepal.commons.logging.sink;

import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.drizzlepal.commons.logging.TraceLogRequestRecord;

import jakarta.servlet.http.HttpServletRequest;

/**
 * HTTP 调用的请求记录读取器：从 Spring {@link RequestContextHolder} 中提取当前请求的 URI 与请求头，
 * 对敏感头部（授权、Cookie、Token、Secret）进行脱敏，构造 {@link TraceLogRequestRecord} 用于操作审计日志采集。
 * 非 HTTP 请求线程返回 {@code null}。
 */
public final class HttpRecordReader {

    /**
     * 从 Spring {@link RequestContextHolder} 中提取当前请求的 URI 与请求头，
     * 对敏感头部（授权、Cookie、Token、Secret）进行脱敏，构造 {@link TraceLogRequestRecord} 用于操作审计日志采集。
     * 非 HTTP 请求线程返回 {@code null}。
     *
     * @return 请求记录；若当前线程无 HTTP 请求上下文则返回 {@code null}
     */
    static TraceLogRequestRecord read() {
        RequestAttributes ra = RequestContextHolder.getRequestAttributes();
        if (!(ra instanceof ServletRequestAttributes attrs)) {
            return null;
        }
        HttpServletRequest request = attrs.getRequest();
        Map<String, Object> headers = new LinkedHashMap<>();
        Enumeration<String> names = request.getHeaderNames(); // 只取一次
        while (names != null && names.hasMoreElements()) {
            String name = names.nextElement();
            String value = request.getHeader(name);
            if (value != null) {
                headers.put(name, mask(name, value)); // 敏感头脱敏
            }
        }
        return new TraceLogRequestRecord(request.getRequestURI(), headers, false);
    }

    private static String mask(String name, String value) {
        String n = name.toLowerCase();
        return (n.equals("authorization") || n.equals("cookie") || n.contains("token") || n.contains("secret")) ? "***"
                : value;
    }
}