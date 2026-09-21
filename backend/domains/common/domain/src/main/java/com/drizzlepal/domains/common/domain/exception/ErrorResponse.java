package com.drizzlepal.domains.common.domain.exception;

/**
 * 统一错误响应体：被 Web 异常处理器与网关限流共用，序列化到 HTTP 响应体。
 *
 * @param code
 *        错误码（如 RATE_LIMITED、INTERNAL_ERROR）
 * @param type
 *        错误类型分类
 * @param message
 *        错误描述信息
 */
public record ErrorResponse(String code, String type, String message) { }
