package com.drizzlepal.commons.web.exception;

/**
 * MVC 全局异常处理的统一响应体。
 * <p>
 * HTTP 协议已表达的语义不在此重复承载：状态码走 HTTP status、traceId 由 {@code TraceIdFilter} 回写响应头
 * {@code X-Trace-Id}。此处仅保留业务错误语义字段。
 *
 * @param code
 *        错误码，分层异常由具体子类类名派生，框架异常使用大写常量
 * @param type
 *        错误类型分类，取值 DOMAIN/APPLICATION/INFRASTRUCTURE/VALIDATION/REQUEST/SYSTEM
 * @param message
 *        人类可读的错误信息
 */
public record ErrorResponse(String code, String type, String message) { }
