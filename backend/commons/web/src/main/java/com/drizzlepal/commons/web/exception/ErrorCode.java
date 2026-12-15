package com.drizzlepal.commons.web.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.drizzlepal.domains.common.application.exception.ApplicationException;
import com.drizzlepal.domains.common.domain.exception.DomainException;
import com.drizzlepal.domains.common.domain.exception.ErrorResponse;
import com.drizzlepal.domains.common.domain.exception.InfrastructureException;
import com.drizzlepal.domains.common.domain.exception.NotFoundException;

/**
 * 统一错误码枚举：集中定义所有标准错误码及其元数据（HTTP 状态、错误类型、默认码、默认消息）。
 *
 * <p>
 * 设计原则：
 * <ul>
 *   <li>每个错误码唯一对应一个 HTTP 状态码与 {@link ErrorType}，避免魔法字符串散落</li>
 *   <li>业务异常（Domain/Application/Validation）走 400，鉴权异常走 403，系统异常走 500</li>
 *   <li>新增错误码只需在此枚举添加，无需修改 {@link GlobalExceptionHandler}</li>
 * </ul>
 */
public enum ErrorCode {

    /**
     * 参数校验失败：{@code @Valid}/{@code @Validated} 绑定或约束校验未通过。
     */
    INVALID_PARAMETER(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "INVALID_PARAMETER", "参数校验失败"),

    /**
     * 请求体解析失败：JSON 反序列化异常或 {@code @JsonCreator} 抛出业务异常。
     */
    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "INVALID_REQUEST_BODY", "请求体解析失败"),

    /**
     * 缺少必填请求参数。
     */
    MISSING_PARAMETER(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "MISSING_PARAMETER", "缺少请求参数"),

    /**
     * 请求参数类型不匹配：如 String 传给 Long 字段。
     */
    TYPE_MISMATCH(HttpStatus.BAD_REQUEST, ErrorType.VALIDATION, "TYPE_MISMATCH", "请求参数类型不匹配"),

    /**
     * 领域异常：具体错误码由 {@link DomainException#getErrorCode()} 提供。
     */
    DOMAIN_ERROR(HttpStatus.BAD_REQUEST, ErrorType.DOMAIN, null, null),

    /**
     * 应用异常：具体错误码由 {@link ApplicationException#getErrorCode()} 提供。
     */
    APPLICATION_ERROR(HttpStatus.BAD_REQUEST, ErrorType.APPLICATION, null, null),

    /**
     * 访问被拒绝：认证通过但无资源访问权限，具体原因由异常消息说明。
     */
    ACCESS_DENIED(HttpStatus.FORBIDDEN, ErrorType.AUTHORIZATION, null, null),

    /**
     * 权限不足：注解式权限校验（{@code @RequirePermission}）未通过。
     */
    PERMISSION_DENIED(HttpStatus.FORBIDDEN, ErrorType.AUTHORIZATION, "PERMISSION_DENIED", "权限不足"),

    /**
     * 资源不存在：{@link NotFoundException} 抛出，具体错误码由异常提供。
     */
    NOT_FOUND(HttpStatus.NOT_FOUND, ErrorType.NOT_FOUND, null, null),

    /**
     * 请求路径资源不存在：Spring MVC {@code NoResourceFoundException}。
     */
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, ErrorType.REQUEST, "NOT_FOUND", "请求资源不存在"),

    /**
     * HTTP 方法不支持：如对 GET 接口发起 POST 请求。
     */
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, ErrorType.REQUEST, "METHOD_NOT_ALLOWED", "请求方法不支持"),

    /**
     * 媒体类型不支持：Content-Type 不在接口接受范围内。
     */
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorType.REQUEST, "UNSUPPORTED_MEDIA_TYPE", "请求媒体类型不支持"),

    /**
     * 服务器内部错误：未预期的异常兜底。
     */
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, ErrorType.SYSTEM, "INTERNAL_ERROR", "服务器内部错误"),

    /**
     * 基础设施异常：数据库/Redis/外部服务调用失败，具体错误码由 {@link InfrastructureException} 提供。
     */
    INFRASTRUCTURE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, ErrorType.INFRASTRUCTURE, null, null);

    /**
     * 对应的 HTTP 状态码。
     */
    private final HttpStatus httpStatus;

    /**
     * 错误类型分类。
     */
    private final ErrorType errorType;

    /**
     * 默认错误码；为 {@code null} 时使用枚举名。
     */
    private final String defaultCode;

    /**
     * 默认错误消息；为 {@code null} 时使用 HTTP 状态码的原因短语。
     */
    private final String defaultMessage;

    /**
     * 构造错误码枚举项。
     *
     * @param httpStatus     HTTP 状态码
     * @param errorType      错误类型分类
     * @param defaultCode    默认错误码，{@code null} 表示使用枚举名
     * @param defaultMessage 默认错误消息，{@code null} 表示使用 HTTP 状态码原因短语
     */
    ErrorCode(HttpStatus httpStatus, ErrorType errorType, String defaultCode, String defaultMessage) {
        this.httpStatus = httpStatus;
        this.errorType = errorType;
        this.defaultCode = defaultCode;
        this.defaultMessage = defaultMessage;
    }

    /**
     * 获取对应的 HTTP 状态码。
     *
     * @return HTTP 状态码
     */
    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    /**
     * 获取错误类型分类。
     *
     * @return 错误类型
     */
    public ErrorType getErrorType() {
        return errorType;
    }

    /**
     * 获取默认错误码（显式指定值优先，缺省为枚举名）。
     *
     * @return 默认错误码
     */
    public String getDefaultCode() {
        return defaultCode != null ? defaultCode : name();
    }

    /**
     * 获取默认错误消息（可能为 {@code null}）。
     *
     * @return 默认错误消息
     */
    public String getDefaultMessage() {
        return defaultMessage;
    }

    /**
     * 在默认消息后追加细节，形成「默认消息: 细节」的展示文本。
     *
     * @param detail 具体细节，如缺少的参数名、不支持的请求方法
     * @return 追加细节后的消息；默认消息为空时直接返回细节
     */
    public String messageWithDetail(String detail) {
        return defaultMessage != null ? defaultMessage + ": " + detail : detail;
    }

    /**
     * 构建标准错误响应体。
     *
     * @param code    业务错误码，为 {@code null} 时使用默认码
     * @param message 错误消息，为 {@code null} 时使用默认消息
     * @param traceId 链路追踪 ID
     * @return 统一错误响应体
     */
    public ErrorResponse build(String code, String message, String traceId) {
        return new ErrorResponse(code != null ? code : getDefaultCode(), errorType.name(), resolveMessage(message), traceId);
    }

    /**
     * 构建标准错误响应实体（含 HTTP 状态码）。
     *
     * @param code    业务错误码，为 {@code null} 时使用默认码
     * @param message 错误消息，为 {@code null} 时使用默认消息
     * @param traceId 链路追踪 ID
     * @return 包含状态码与错误体的响应实体
     */
    public ResponseEntity<ErrorResponse> toResponse(String code, String message, String traceId) {
        return ResponseEntity.status(httpStatus).body(build(code, message, traceId));
    }

    /**
     * 构建带细节的响应实体：消息为「默认消息: 细节」。
     *
     * @param detail  具体细节
     * @param traceId 链路追踪 ID
     * @return 包含状态码与错误体的响应实体
     */
    public ResponseEntity<ErrorResponse> toResponseWithDetail(String detail, String traceId) {
        return toResponse(null, messageWithDetail(detail), traceId);
    }

    /**
     * 解析最终展示消息：显式消息优先，其次默认消息，最后回退到 HTTP 状态码原因短语。
     *
     * @param message 显式消息
     * @return 最终展示消息
     */
    private String resolveMessage(String message) {
        if (message != null) {
            return message;
        }
        return defaultMessage != null ? defaultMessage : httpStatus.getReasonPhrase();
    }

}
