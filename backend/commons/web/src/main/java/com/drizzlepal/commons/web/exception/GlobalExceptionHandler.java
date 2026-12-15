package com.drizzlepal.commons.web.exception;

import java.util.stream.Collectors;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.security.PermissionDeniedException;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.exception.ApplicationException;
import com.drizzlepal.domains.common.domain.exception.DomainException;
import com.drizzlepal.domains.common.domain.exception.ErrorResponse;
import com.drizzlepal.domains.common.domain.exception.InfrastructureException;
import com.drizzlepal.domains.common.domain.exception.NotFoundException;

import jakarta.validation.ConstraintViolationException;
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
 * MVC 全局异常处理器：将分层异常与框架异常统一转换为 {@link ErrorResponse}。
 *
 * <p>
 * 全部状态码、错误码与消息模板集中在 {@link ErrorCode}，本类只负责「异常 → 错误码」的路由，
 * 新增错误类型无需修改处理逻辑。
 * </p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理领域异常，映射为 HTTP 400。
     *
     * @param ex 领域异常
     * @return 统一错误响应
     */
    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ErrorResponse> handleDomainException(DomainException ex) {
        LogUtils.warn("领域异常 code={} message={}", ex.getErrorCode(), ex.getMessage());
        return ErrorCode.DOMAIN_ERROR.toResponse(ex.getErrorCode(), ex.getMessage(), TraceId.get());
    }

    /**
     * 处理资源不存在异常，映射为 HTTP 404。
     *
     * @param ex 资源不存在异常
     * @return 统一错误响应
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFoundException(NotFoundException ex) {
        LogUtils.warn("资源不存在 code={} message={}", ex.getErrorCode(), ex.getMessage());
        return ErrorCode.NOT_FOUND.toResponse(ex.getErrorCode(), ex.getMessage(), TraceId.get());
    }

    /**
     * 处理应用异常，映射为 HTTP 400。
     *
     * @param ex 应用异常
     * @return 统一错误响应
     */
    @ExceptionHandler(ApplicationException.class)
    public ResponseEntity<ErrorResponse> handleApplicationException(ApplicationException ex) {
        LogUtils.warn("应用异常 code={} message={}", ex.getErrorCode(), ex.getMessage());
        return ErrorCode.APPLICATION_ERROR.toResponse(ex.getErrorCode(), ex.getMessage(), TraceId.get());
    }

    /**
     * 处理访问被拒绝异常，映射为 HTTP 403。
     *
     * @param ex 访问被拒绝异常
     * @return 统一错误响应
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        LogUtils.warn("访问被拒绝 code={} message={}", ex.getErrorCode(), ex.getMessage());
        return ErrorCode.ACCESS_DENIED.toResponse(ex.getErrorCode(), ex.getMessage(), TraceId.get());
    }

    /**
     * 处理权限不足异常（注解式权限校验），映射为 HTTP 403。
     *
     * @param ex 权限不足异常
     * @return 统一错误响应
     */
    @ExceptionHandler(PermissionDeniedException.class)
    public ResponseEntity<ErrorResponse> handlePermissionDenied(PermissionDeniedException ex) {
        LogUtils.warn("权限不足 resourceId={} message={}", ex.getResourceId(), ex.getMessage());
        return ErrorCode.PERMISSION_DENIED.toResponse(null, ex.getMessage(), TraceId.get());
    }

    /**
     * 处理基础设施异常，映射为 HTTP 500。
     *
     * <p>
     * 注意：{@link InfrastructureException} 是接口，Spring 的异常深度比较只沿父类链展开，
     * 因此该处理器不直接注册为 {@code @ExceptionHandler}，而是由 {@link #handleException(Throwable)}
     * 在解包后调用，行为与原实现保持一致。
     * </p>
     *
     * @param ex 基础设施异常
     * @return 统一错误响应
     */
    ResponseEntity<ErrorResponse> handleInfrastructureException(Throwable ex) {
        InfrastructureException infraEx = (InfrastructureException) ex;
        LogUtils.error(ex, "基础设施异常 code={} message={}", infraEx.getErrorCode(), ex.getMessage());
        return ErrorCode.INFRASTRUCTURE_ERROR.toResponse(infraEx.getErrorCode(), ex.getMessage(), TraceId.get());
    }

    /**
     * 处理 Spring MVC 参数校验异常（{@code @Valid} 绑定失败）。
     *
     * @param ex 参数校验异常
     * @return 统一错误响应
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage()).collect(Collectors.joining("; "));
        LogUtils.warn("参数校验失败 message={}", message);
        return ErrorCode.INVALID_PARAMETER.toResponse(null, message, TraceId.get());
    }

    /**
     * 处理 Jakarta Validation 约束校验异常（{@code @Validated} 方法级校验失败）。
     *
     * @param ex 约束校验异常
     * @return 统一错误响应
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("; "));
        LogUtils.warn("参数约束校验失败 message={}", message);
        return ErrorCode.INVALID_PARAMETER.toResponse(null, message, TraceId.get());
    }

    /**
     * 处理请求体解析失败。
     *
     * <p>
     * 反序列化过程中若 {@code @JsonCreator} 抛出领域异常（如图结构校验失败），Jackson 会将其包装为解析失败，
     * 这里向下解包并把真实错误信息回传。
     * </p>
     *
     * @param ex 请求体解析异常
     * @return 统一错误响应
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        Throwable root = ex;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        if (root instanceof DomainException domainException) {
            LogUtils.warn("请求体业务校验失败 code={} message={}", domainException.getErrorCode(), domainException.getMessage());
            return ErrorCode.DOMAIN_ERROR.toResponse(domainException.getErrorCode(), domainException.getMessage(), TraceId.get());
        }
        LogUtils.warn("请求体解析失败 message={}", ex.getMessage());
        return ErrorCode.INVALID_REQUEST_BODY.toResponse(null, null, TraceId.get());
    }

    /**
     * 处理缺少请求参数异常，映射为 HTTP 400。
     *
     * @param ex 缺少参数异常
     * @return 统一错误响应
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
        LogUtils.warn("缺少请求参数 name={}", ex.getParameterName());
        return ErrorCode.MISSING_PARAMETER.toResponseWithDetail(ex.getParameterName(), TraceId.get());
    }

    /**
     * 处理请求参数类型不匹配异常，映射为 HTTP 400。
     *
     * @param ex 类型不匹配异常
     * @return 统一错误响应
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        LogUtils.warn("请求参数类型不匹配 name={}", ex.getName());
        return ErrorCode.TYPE_MISMATCH.toResponseWithDetail(ex.getName(), TraceId.get());
    }

    /**
     * 处理请求方法不支持异常，映射为 HTTP 405。
     *
     * @param ex 请求方法不支持异常
     * @return 统一错误响应
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        LogUtils.warn("请求方法不支持 method={}", ex.getMethod());
        return ErrorCode.METHOD_NOT_ALLOWED.toResponseWithDetail(ex.getMethod(), TraceId.get());
    }

    /**
     * 处理请求媒体类型不支持异常，映射为 HTTP 415。
     *
     * @param ex 媒体类型不支持异常
     * @return 统一错误响应
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        LogUtils.warn("请求媒体类型不支持 contentType={}", ex.getContentType());
        return ErrorCode.UNSUPPORTED_MEDIA_TYPE.toResponse(null, null, TraceId.get());
    }

    /**
     * 处理请求路径资源不存在异常，映射为 HTTP 404。
     *
     * @param ex 资源不存在异常
     * @return 统一错误响应
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException ex) {
        LogUtils.warn("请求资源不存在 resourcePath={}", ex.getResourcePath());
        return ErrorCode.RESOURCE_NOT_FOUND.toResponseWithDetail(ex.getResourcePath(), TraceId.get());
    }

    /**
     * 兜底处理未预期的异常，先递归查找已知分层异常再转换为统一错误响应。
     *
     * @param ex 未预期异常
     * @return 统一错误响应
     */
    @ExceptionHandler(Throwable.class)
    public ResponseEntity<ErrorResponse> handleException(Throwable ex) {
        Throwable cause = findKnownCause(ex);
        if (cause instanceof PermissionDeniedException permissionDeniedException) {
            return handlePermissionDenied(permissionDeniedException);
        }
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
            return handleInfrastructureException(cause);
        }
        LogUtils.error(ex, "未预期异常");
        return ErrorCode.INTERNAL_ERROR.toResponse(null, null, TraceId.get());
    }

    /**
     * 沿异常因果链查找第一个已知的分层异常。
     *
     * @param exception 原始异常
     * @return 命中的已知异常；未命中返回 {@code null}
     */
    private Throwable findKnownCause(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof PermissionDeniedException || current instanceof AccessDeniedException
                    || current instanceof DomainException || current instanceof ApplicationException
                    || current instanceof InfrastructureException) {
                return current;
            }
            current = current.getCause();
        }
        return null;
    }

}
