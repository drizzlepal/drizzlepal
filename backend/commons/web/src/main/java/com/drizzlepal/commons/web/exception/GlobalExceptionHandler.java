package com.drizzlepal.commons.web.exception;

import java.util.Objects;
import java.util.stream.Collectors;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.exception.ApplicationException;
import com.drizzlepal.domains.common.domain.exception.DomainException;
import com.drizzlepal.domains.common.domain.exception.ErrorResponse;
import com.drizzlepal.domains.common.domain.exception.NotFoundException;
import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * MVC 全局异常处理器，将分层异常与框架异常统一转换为 {@link ErrorResponse}。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理领域异常，映射为 HTTP 400。
     */
    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ErrorResponse> handleDomainException(DomainException ex) {
        LogUtils.warn("领域异常 code={} message={}", ex.getErrorCode(), ex.getMessage());
        return build(HttpStatus.BAD_REQUEST, "DOMAIN", ex.getErrorCode(), ex.getMessage());
    }

    /**
     * 处理资源不存在异常，映射为 HTTP 404。
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFoundException(NotFoundException ex) {
        LogUtils.warn("资源不存在 code={} message={}", ex.getErrorCode(), ex.getMessage());
        return build(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getErrorCode(), ex.getMessage());
    }

    /**
     * 处理应用异常，映射为 HTTP 400。
     */
    @ExceptionHandler(ApplicationException.class)
    public ResponseEntity<ErrorResponse> handleApplicationException(ApplicationException ex) {
        LogUtils.warn("应用异常 code={} message={}", ex.getErrorCode(), ex.getMessage());
        return build(HttpStatus.BAD_REQUEST, "APPLICATION", ex.getErrorCode(), ex.getMessage());
    }

    /**
     * 处理访问被拒绝异常，映射为 HTTP 403。
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        LogUtils.warn("访问被拒绝 message={}", ex.getMessage());
        return build(HttpStatus.FORBIDDEN, "AUTHORIZATION", ex.getErrorCode(), ex.getMessage());
    }

    /**
     * 处理基础设施异常，映射为 HTTP 500。
     *
     * @param ex 基础设施异常
     * @return 统一错误响应
     */
    public ResponseEntity<ErrorResponse> handleInfrastructureException(Throwable ex) {
        InfrastructureException infraEx = (InfrastructureException) ex;
        LogUtils.error(ex, "基础设施异常 code={} message={}", infraEx.getErrorCode(), ex.getMessage());
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INFRASTRUCTURE", infraEx.getErrorCode(), ex.getMessage());
    }

    /**
     * 处理 Spring MVC 参数校验异常（{@code @Valid} 绑定失败）。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage()).collect(Collectors.joining("; "));
        LogUtils.warn("参数校验失败 message={}", message);
        return build(HttpStatus.BAD_REQUEST, "VALIDATION", "INVALID_PARAMETER", message);
    }

    /**
     * 处理 Jakarta Validation 约束校验异常（{@code @Validated} 方法级校验失败）。
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("; "));
        LogUtils.warn("参数约束校验失败 message={}", message);
        return build(HttpStatus.BAD_REQUEST, "VALIDATION", "INVALID_PARAMETER", message);
    }

    /**
     * 处理请求体解析失败。
     *
     * <p>
     * 反序列化过程中若 {@code @JsonCreator} 抛出领域异常（如图结构校验失败），Jackson 会将其包装为解析失败，
     * 这里向下解包并把真实错误信息回传。
     * </p>
     *
     * @param ex 解析异常
     * @return 统一错误响应
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        // Jackson 会把 @JsonCreator 内抛出的业务异常包成「解析失败」，
        // 向下解包，把真实的图校验错误（如「图存在环」）回传给调用方。
        Throwable root = ex;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        if (root instanceof DomainException domainException) {
            LogUtils.warn("请求体业务校验失败 code={} message={}", domainException.getErrorCode(), domainException.getMessage());
            return build(HttpStatus.BAD_REQUEST, "DOMAIN", domainException.getErrorCode(),
                    domainException.getMessage());
        }
        LogUtils.warn("请求体解析失败 message={}", ex.getMessage());
        return build(HttpStatus.BAD_REQUEST, "VALIDATION", "INVALID_REQUEST_BODY", "请求体解析失败");
    }

    /**
     * 处理缺少请求参数异常，映射为 HTTP 400。
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
        LogUtils.warn("缺少请求参数 name={}", ex.getParameterName());
        return build(HttpStatus.BAD_REQUEST, "VALIDATION", "MISSING_PARAMETER", "缺少请求参数: " + ex.getParameterName());
    }

    /**
     * 处理请求参数类型不匹配异常，映射为 HTTP 400。
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        LogUtils.warn("请求参数类型不匹配 name={}", ex.getName());
        return build(HttpStatus.BAD_REQUEST, "VALIDATION", "TYPE_MISMATCH", "请求参数类型不匹配: " + ex.getName());
    }

    /**
     * 处理请求方法不支持异常，映射为 HTTP 405。
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        LogUtils.warn("请求方法不支持 method={}", ex.getMethod());
        return build(HttpStatus.METHOD_NOT_ALLOWED, "REQUEST", "METHOD_NOT_ALLOWED", "请求方法不支持: " + ex.getMethod());
    }

    /**
     * 处理请求媒体类型不支持异常，映射为 HTTP 415。
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        LogUtils.warn("请求媒体类型不支持 contentType={}", ex.getContentType());
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "REQUEST", "UNSUPPORTED_MEDIA_TYPE", "请求媒体类型不支持");
    }

    /**
     * 处理资源不存在异常，映射为 HTTP 404。
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException ex) {
        LogUtils.warn("请求资源不存在 resourcePath={}", ex.getResourcePath());
        return build(HttpStatus.NOT_FOUND, "REQUEST", "NOT_FOUND", "请求资源不存在: " + ex.getResourcePath());
    }

    /**
     * 兜底处理未预期的异常，先递归查找已知分层异常再转换为统一错误响应。
     */
    @ExceptionHandler(Throwable.class)
    public ResponseEntity<ErrorResponse> handleException(Throwable ex) {
        Throwable cause = findKnownCause(ex);
        if (cause instanceof AccessDeniedException accessDeniedException) {
            return handleAccessDenied(accessDeniedException);
        }
        if (cause instanceof DomainException domainException) {
            return handleDomainException(domainException);
        }
        if (cause instanceof ApplicationException applicationException) {
            return handleApplicationException(applicationException);
        }
        if (cause instanceof InfrastructureException) {
            return handleInfrastructureException((Throwable) cause);
        }
        LogUtils.error(ex, "未预期异常");
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "SYSTEM", "INTERNAL_ERROR", "服务器内部错误");
    }

    private Throwable findKnownCause(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof AccessDeniedException || current instanceof DomainException
                    || current instanceof ApplicationException || current instanceof InfrastructureException) {
                return current;
            }
            current = current.getCause();
        }
        return null;
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String type, String code, String message) {
        // traceId 由 TraceIdFilter 绑定到当前线程 MDC（请求头 X-Trace-Id 透传或自动生成），
        // 既回写响应头，也带入响应体供前端 toast 展示（增强报障闭环）。
        ErrorResponse body = new ErrorResponse(code, type, message == null ? status.getReasonPhrase() : message,
                TraceId.get());
        if (Objects.nonNull(status)) {
            return ResponseEntity.status(status).body(body);
        } else {
            return ResponseEntity.ok(body);
        }
    }

}
