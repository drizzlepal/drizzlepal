package com.drizzlepal.domains.common.domain.exception;

/**
 * 统一错误响应体：被 Web 异常处理器与网关限流共用，序列化到 HTTP 响应体。
 */
public record ErrorResponse(String code, String type, String message) { }
