package com.drizzlepal.commons.web.exception;

import java.time.Instant;

/**
 * MVC 全局异常处理的统一响应体。
 *
 * @param status
 *        HTTP 状态码
 * @param code
 *        错误码，分层异常由具体子类类名派生，框架异常使用大写常量
 * @param type
 *        错误类型分类，取值 DOMAIN/APPLICATION/INFRASTRUCTURE/VALIDATION/REQUEST/SYSTEM
 * @param message
 *        人类可读的错误信息
 * @param traceId
 *        当前请求链路 traceId
 * @param timestamp
 *        异常发生时间
 */
public record ErrorResponse(int status, String code, String type, String message, String traceId, Instant timestamp) { }
