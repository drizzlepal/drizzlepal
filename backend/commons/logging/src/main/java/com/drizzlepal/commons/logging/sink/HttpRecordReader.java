package com.drizzlepal.commons.logging.sink;

import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.drizzlepal.commons.logging.TraceLogRequestRecord;

import jakarta.servlet.http.HttpServletRequest;

public final class HttpRecordReader {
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
        return new TraceLogRequestRecord(request.getRequestURI(), request.getMethod(), headers);
    }

    private static String mask(String name, String value) {
        String n = name.toLowerCase();
        return (n.equals("authorization") || n.equals("cookie") || n.contains("token") || n.contains("secret")) ? "***"
                : value;
    }
}