package com.drizzlepal.commons.web.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.exception.ApplicationException;
import com.drizzlepal.domains.common.domain.exception.DomainException;
import com.drizzlepal.domains.common.domain.exception.ErrorResponse;
import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerExtraDomainServiceTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldUnwrapDomainExceptionFromBodyParseFailure() {
        TestDomainException domain = new TestDomainException("图存在环");
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("bad", domain);
        TestIo.input("body", "bad");
        ResponseEntity<ErrorResponse> response = handler.handleHttpMessageNotReadable(ex);
        TestIo.output("code", response.getBody().code());
        assertEquals(400, response.getStatusCode().value());
        assertEquals(domain.getErrorCode(), response.getBody().code());
    }

    @Test
    void shouldRouteNestedKnownExceptions() {
        TestDomainException domain = new TestDomainException("domain");
        ResponseEntity<ErrorResponse> domainResponse = handler
                .handleException(new RuntimeException(new IllegalStateException(domain)));
        TestIo.input("cause", "domain");
        TestIo.output("domainCode", domainResponse.getBody().code());
        assertEquals(domain.getErrorCode(), domainResponse.getBody().code());

        TestApplicationException application = new TestApplicationException("app");
        ResponseEntity<ErrorResponse> appResponse = handler
                .handleException(new RuntimeException(new IllegalStateException(application)));
        assertEquals(application.getErrorCode(), appResponse.getBody().code());

        TestInfrastructureException infrastructure = new TestInfrastructureException("infra");
        ResponseEntity<ErrorResponse> infraResponse = handler
                .handleException(new RuntimeException(new IllegalStateException(infrastructure)));
        assertEquals(infrastructure.getErrorCode(), infraResponse.getBody().code());

        AccessDeniedException denied = new AccessDeniedException("denied");
        ResponseEntity<ErrorResponse> deniedResponse = handler.handleException(new RuntimeException(denied));
        assertEquals(denied.getErrorCode(), deniedResponse.getBody().code());
    }

    @Test
    void shouldUseReasonPhraseWhenMessageMissing() {
        TestIo.input("message", "null");
        TestIo.output("message", handler.handleDomainException(new TestDomainException(null)).getBody().message());
        assertNotNull(handler.handleDomainException(new TestDomainException(null)).getBody().message());
    }

    static class TestDomainException extends DomainException {

        TestDomainException(String message) {
            super(message);
        }

    }

    static class TestApplicationException extends ApplicationException {

        TestApplicationException(String message) {
            super(message);
        }

    }

    static class TestInfrastructureException extends RuntimeException implements InfrastructureException {

        TestInfrastructureException(String message) {
            super(message);
        }

    }

}
