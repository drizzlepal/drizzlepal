package com.drizzlepal.domains.common.domain.exception;

/**
 * 统一错误响应体：被 Web 异常处理器与网关限流共用，序列化到 HTTP 响应体。
 *
 * <p>
 * 状态码走 HTTP status，traceId 既回写到 {@code X-Trace-Id} 响应头，也带入响应体 供前端 toast
 * 直接展示（增强报障闭环）。
 * </p>
 *
 * @param code
 *        错误码（如 RATE_LIMITED、INTERNAL_ERROR）
 * @param type
 *        错误类型分类
 * @param message
 *        错误描述信息
 * @param traceId
 *        链路追踪标识（与 {@code X-Trace-Id} 响应头一致，未设置时为 {@code null}）
 */
public record ErrorResponse(String code, String type, String message, String traceId) { }
