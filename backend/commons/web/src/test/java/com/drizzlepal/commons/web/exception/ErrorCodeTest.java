package com.drizzlepal.commons.web.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.exception.ErrorResponse;

/**
 * {@link ErrorCode} 元数据与响应构建行为测试。
 */
class ErrorCodeTest {

    @Test
    void exposesHttpStatusAndErrorType() {
        TestIo.input("code", "PERMISSION_DENIED");

        assertEquals(HttpStatus.FORBIDDEN, ErrorCode.PERMISSION_DENIED.getHttpStatus());
        assertEquals(ErrorType.AUTHORIZATION, ErrorCode.PERMISSION_DENIED.getErrorType());

        TestIo.output("status", ErrorCode.PERMISSION_DENIED.getHttpStatus().value());
        TestIo.output("type", ErrorCode.PERMISSION_DENIED.getErrorType());
    }

    @Test
    void defaultCodeFallsBackToEnumName() {
        TestIo.input("codes", "explicit vs implicit");

        assertEquals("INVALID_PARAMETER", ErrorCode.INVALID_PARAMETER.getDefaultCode());
        assertEquals("DOMAIN_ERROR", ErrorCode.DOMAIN_ERROR.getDefaultCode());

        TestIo.output("defaultCode", ErrorCode.DOMAIN_ERROR.getDefaultCode());
    }

    @Test
    void messageWithDetailAppendsToDefaultMessage() {
        TestIo.input("detail", "page");

        assertEquals("缺少请求参数: page", ErrorCode.MISSING_PARAMETER.messageWithDetail("page"));
        assertEquals("page", ErrorCode.DOMAIN_ERROR.messageWithDetail("page"));

        TestIo.output("message", ErrorCode.MISSING_PARAMETER.messageWithDetail("page"));
    }

    @Test
    void buildPrefersExplicitCodeAndMessage() {
        TestIo.input("build", "explicit code + message");

        ErrorResponse response = ErrorCode.INVALID_PARAMETER.build("CUSTOM_CODE", "自定义消息", "trace-1");

        assertEquals("CUSTOM_CODE", response.code());
        assertEquals("自定义消息", response.message());
        assertEquals("trace-1", response.traceId());
        assertEquals("VALIDATION", response.type());

        TestIo.output("code", response.code());
        TestIo.output("message", response.message());
    }

    @Test
    void buildFallsBackToDefaultsAndReasonPhrase() {
        TestIo.input("build", "null code + null message");

        ErrorResponse withDefault = ErrorCode.MISSING_PARAMETER.build(null, null, "trace-2");
        assertEquals("MISSING_PARAMETER", withDefault.code());
        assertEquals("缺少请求参数", withDefault.message());

        ErrorResponse withReasonPhrase = ErrorCode.DOMAIN_ERROR.build(null, null, "trace-3");
        assertEquals("DOMAIN_ERROR", withReasonPhrase.code());
        assertEquals(HttpStatus.BAD_REQUEST.getReasonPhrase(), withReasonPhrase.message());

        TestIo.output("code", withReasonPhrase.code());
        TestIo.output("message", withReasonPhrase.message());
    }

    @Test
    void toResponseCarriesHttpStatus() {
        TestIo.input("toResponse", "PERMISSION_DENIED");

        ResponseEntity<ErrorResponse> response = ErrorCode.PERMISSION_DENIED.toResponse(null, "权限不足", "trace-4");

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("PERMISSION_DENIED", response.getBody().code());
        assertEquals("权限不足", response.getBody().message());

        TestIo.output("status", response.getStatusCode().value());
        TestIo.output("code", response.getBody().code());
    }

    @Test
    void toResponseWithDetailBuildsMessageFromDetail() {
        TestIo.input("toResponseWithDetail", "POST");

        ResponseEntity<ErrorResponse> response = ErrorCode.METHOD_NOT_ALLOWED.toResponseWithDetail("POST", "trace-5");

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertEquals("请求方法不支持: POST", response.getBody().message());

        TestIo.output("message", response.getBody().message());
    }

    @Test
    void getDefaultMessageIsNullWhenNotConfigured() {
        TestIo.input("defaultMessage", "DOMAIN_ERROR");

        assertNull(ErrorCode.DOMAIN_ERROR.getDefaultMessage());
        assertEquals("权限不足", ErrorCode.PERMISSION_DENIED.getDefaultMessage());

        TestIo.output("defaultMessage", ErrorCode.DOMAIN_ERROR.getDefaultMessage());
    }

}
