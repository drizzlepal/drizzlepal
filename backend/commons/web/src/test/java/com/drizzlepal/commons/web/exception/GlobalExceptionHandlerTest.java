package com.drizzlepal.commons.web.exception;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.exception.ApplicationException;
import com.drizzlepal.domains.common.domain.exception.ErrorResponse;
import com.drizzlepal.domains.common.domain.exception.DomainException;
import com.drizzlepal.domains.common.domain.exception.InfrastructureException;
import jakarta.validation.ConstraintViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class GlobalExceptionHandlerTest {

    private static final class TestDomainException extends DomainException {

        private TestDomainException(String message) {
            super(message);
        }

    }

    private static final class TestApplicationException extends ApplicationException {

        private TestApplicationException(String message) {
            super(message);
        }

    }

    private static final class TestInfrastructureException extends RuntimeException implements InfrastructureException {

        private TestInfrastructureException(String message) {
            super(message);
        }

    }

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsDomainExceptionToBadRequest() {
        ResponseEntity<ErrorResponse> response = handler.handleDomainException(new TestDomainException("用户名已存在"));
        TestIo.input("exception", "DomainException");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        TestIo.output("type", response.getBody().type());
        assertEquals(400, response.getStatusCode().value());
        assertEquals("TestDomain", response.getBody().code());
        assertEquals("DOMAIN", response.getBody().type());
    }

    @Test
    void mapsApplicationExceptionToBadRequest() {
        ResponseEntity<ErrorResponse> response = handler
                .handleApplicationException(new TestApplicationException("实体不存在"));
        TestIo.input("exception", "ApplicationException");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        TestIo.output("type", response.getBody().type());
        assertEquals(400, response.getStatusCode().value());
        assertEquals("TestApplication", response.getBody().code());
        assertEquals("APPLICATION", response.getBody().type());
    }

    @Test
    void mapsInfrastructureExceptionToInternalServerError() {
        ResponseEntity<ErrorResponse> response = handler
                .handleInfrastructureException(new TestInfrastructureException("Redis 访问失败"));
        TestIo.input("exception", "InfrastructureException");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        TestIo.output("type", response.getBody().type());
        assertEquals(500, response.getStatusCode().value());
        assertEquals("TestInfrastructure", response.getBody().code());
        assertEquals("INFRASTRUCTURE", response.getBody().type());
    }

    @Test
    void mapsMethodArgumentNotValidExceptionToInvalidParameter() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "command");
        bindingResult.addError(new FieldError("command", "username", "用户名不能为空"));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(
                (org.springframework.core.MethodParameter) null, bindingResult);
        ResponseEntity<ErrorResponse> response = handler.handleMethodArgumentNotValid(ex);
        TestIo.input("field", "username");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        TestIo.output("type", response.getBody().type());
        TestIo.output("message", response.getBody().message());
        assertEquals(400, response.getStatusCode().value());
        assertEquals("INVALID_PARAMETER", response.getBody().code());
        assertEquals("VALIDATION", response.getBody().type());
        assertFalse(response.getBody().message().isBlank());
    }

    @Test
    void mapsConstraintViolationExceptionToInvalidParameter() {
        ResponseEntity<ErrorResponse> response = handler
                .handleConstraintViolation(new ConstraintViolationException("invalid", Set.of()));
        TestIo.input("exception", "ConstraintViolationException");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        TestIo.output("type", response.getBody().type());
        assertEquals(400, response.getStatusCode().value());
        assertEquals("INVALID_PARAMETER", response.getBody().code());
        assertEquals("VALIDATION", response.getBody().type());
    }

    @Test
    void mapsHttpMessageNotReadableExceptionToInvalidRequestBody() {
        ResponseEntity<ErrorResponse> response = handler
                .handleHttpMessageNotReadable(new HttpMessageNotReadableException("cannot read"));
        TestIo.input("exception", "HttpMessageNotReadableException");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        TestIo.output("type", response.getBody().type());
        assertEquals(400, response.getStatusCode().value());
        assertEquals("INVALID_REQUEST_BODY", response.getBody().code());
        assertEquals("VALIDATION", response.getBody().type());
    }

    @Test
    void mapsMissingServletRequestParameterExceptionToMissingParameter() {
        ResponseEntity<ErrorResponse> response = handler
                .handleMissingParameter(new MissingServletRequestParameterException("page", "int"));
        TestIo.input("parameter", "page");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        assertEquals(400, response.getStatusCode().value());
        assertEquals("MISSING_PARAMETER", response.getBody().code());
    }

    @Test
    void mapsMethodArgumentTypeMismatchExceptionToTypeMismatch() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException("abc", Integer.class, "page",
                null, null);
        ResponseEntity<ErrorResponse> response = handler.handleTypeMismatch(ex);
        TestIo.input("parameter", "page");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        assertEquals(400, response.getStatusCode().value());
        assertEquals("TYPE_MISMATCH", response.getBody().code());
    }

    @Test
    void mapsMethodNotSupportedExceptionToMethodNotAllowed() {
        ResponseEntity<ErrorResponse> response = handler
                .handleMethodNotSupported(new HttpRequestMethodNotSupportedException("PUT"));
        TestIo.input("method", "PUT");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        assertEquals(405, response.getStatusCode().value());
        assertEquals("METHOD_NOT_ALLOWED", response.getBody().code());
    }

    @Test
    void mapsMediaTypeNotSupportedExceptionToUnsupportedMediaType() {
        ResponseEntity<ErrorResponse> response = handler.handleMediaTypeNotSupported(
                new HttpMediaTypeNotSupportedException(MediaType.APPLICATION_XML, List.of(MediaType.APPLICATION_JSON)));
        TestIo.input("contentType", MediaType.APPLICATION_XML_VALUE);
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        assertEquals(415, response.getStatusCode().value());
        assertEquals("UNSUPPORTED_MEDIA_TYPE", response.getBody().code());
    }

    @Test
    void mapsNoResourceFoundExceptionToNotFound() {
        NoResourceFoundException ex = new NoResourceFoundException(HttpMethod.GET, "/api/not-found");
        ResponseEntity<ErrorResponse> response = handler.handleNoResourceFound(ex);
        TestIo.input("resourcePath", "/api/not-found");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        TestIo.output("type", response.getBody().type());
        assertEquals(404, response.getStatusCode().value());
        assertEquals("NOT_FOUND", response.getBody().code());
        assertEquals("REQUEST", response.getBody().type());
    }

    @Test
    void mapsUnknownExceptionToInternalErrorWithoutLeakingMessage() {
        ResponseEntity<ErrorResponse> response = handler.handleException(new IllegalStateException("secret db detail"));
        TestIo.input("exception", "IllegalStateException");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        TestIo.output("type", response.getBody().type());
        TestIo.output("message", response.getBody().message());
        assertEquals(500, response.getStatusCode().value());
        assertEquals("INTERNAL_ERROR", response.getBody().code());
        assertEquals("SYSTEM", response.getBody().type());
        assertFalse(response.getBody().message().contains("secret db detail"));
    }

    @Test
    void unwrapsWrappedAccessDeniedException() {
        AccessDeniedException accessDeniedException = new AccessDeniedException("当前用户不存在或访问令牌无效");
        ResponseEntity<ErrorResponse> response = handler
                .handleException(new RuntimeException(new IllegalStateException(accessDeniedException)));
        TestIo.input("exception", "RuntimeException(IllegalStateException(AccessDeniedException))");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        TestIo.output("type", response.getBody().type());
        assertEquals(403, response.getStatusCode().value());
        assertEquals("AUTHORIZATION", response.getBody().type());
        assertEquals("AccessDenied", response.getBody().code());
        assertEquals("当前用户不存在或访问令牌无效", response.getBody().message());
    }

    @Test
    void mapsUnknownErrorToInternalErrorWithoutLeakingMessage() {
        ResponseEntity<ErrorResponse> response = handler.handleException(new AssertionError("secret error detail"));
        TestIo.input("exception", "AssertionError");
        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
        TestIo.output("type", response.getBody().type());
        TestIo.output("message", response.getBody().message());
        assertEquals(500, response.getStatusCode().value());
        assertEquals("INTERNAL_ERROR", response.getBody().code());
        assertEquals("SYSTEM", response.getBody().type());
        assertEquals("服务器内部错误", response.getBody().message());
    }

    @Test
    void traceIdIsNullWhenNoMdcBound() {
        // 单测不走 TraceIdFilter，MDC 未绑定，响应体 traceId 应为 null
        ResponseEntity<ErrorResponse> response = handler.handleDomainException(new TestDomainException("用户名已存在"));
        TestIo.input("exception", "DomainException");
        TestIo.output("traceId", null);
        assertNull(response.getBody().traceId());
    }

}
