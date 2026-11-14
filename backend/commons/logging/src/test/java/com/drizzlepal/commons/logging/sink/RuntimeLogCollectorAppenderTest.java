package com.drizzlepal.commons.logging.sink;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.drizzlepal.commons.logging.RuntimeLog;
import com.drizzlepal.commons.logging.RuntimeLogBuffer;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.logging.TraceLogRequestRecord;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxy;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.AfterEach;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RuntimeLogCollectorAppenderTest {

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void shouldCollectOnlyWarnAndErrorEvents() {
        RuntimeLogBuffer buffer = mock(RuntimeLogBuffer.class);
        LoggerContext context = new LoggerContext();
        context.start();
        RuntimeLogCollectorAppender appender = new RuntimeLogCollectorAppender(buffer, "svc");
        appender.setContext(context);
        appender.start();

        ILoggingEvent info = mock(ILoggingEvent.class);
        when(info.getLevel()).thenReturn(Level.INFO);
        appender.doAppend(info);
        verify(buffer, never()).enqueueRuntime(any());

        ILoggingEvent warn = mock(ILoggingEvent.class);
        when(warn.getLevel()).thenReturn(Level.WARN);
        when(warn.getInstant()).thenReturn(Instant.now());
        when(warn.getMDCPropertyMap()).thenReturn(Map.of(TraceId.KEY, "trace-1", "deviceId", "device-1"));
        when(warn.getLoggerName()).thenReturn("com.example.Logger");
        when(warn.getThreadName()).thenReturn("main");
        when(warn.getFormattedMessage()).thenReturn("warn message");
        when(warn.getThrowableProxy()).thenReturn(null);
        appender.doAppend(warn);

        ArgumentCaptor<RuntimeLog> captor = ArgumentCaptor.forClass(RuntimeLog.class);
        verify(buffer).enqueueRuntime(captor.capture());
        RuntimeLog captured = captor.getValue();
        TestIo.input("level", "WARN");
        TestIo.output("message", captured.getMessage());
        assertEquals("WARN", captured.getLevel());
        assertEquals("trace-1", captured.getTraceId());
        assertEquals("device-1", captured.getDeviceId());
        assertEquals("svc", captured.getService());
        assertEquals("warn message", captured.getMessage());
        assertNull(captured.getException());
        appender.stop();
    }

    @Test
    void shouldFormatThrowableAndSwallowBufferFailure() {
        RuntimeLogBuffer buffer = mock(RuntimeLogBuffer.class);
        LoggerContext context = new LoggerContext();
        context.start();
        RuntimeLogCollectorAppender appender = new RuntimeLogCollectorAppender(buffer, "svc");
        appender.setContext(context);
        appender.start();

        ILoggingEvent error = mock(ILoggingEvent.class);
        when(error.getLevel()).thenReturn(Level.ERROR);
        when(error.getInstant()).thenReturn(Instant.now());
        when(error.getMDCPropertyMap()).thenReturn(Map.of());
        when(error.getLoggerName()).thenReturn("logger");
        when(error.getThreadName()).thenReturn("worker");
        when(error.getFormattedMessage()).thenReturn("boom");
        when(error.getThrowableProxy()).thenReturn(new ThrowableProxy(new IllegalStateException("bad")));
        appender.doAppend(error);

        ArgumentCaptor<RuntimeLog> captor = ArgumentCaptor.forClass(RuntimeLog.class);
        verify(buffer).enqueueRuntime(captor.capture());
        TestIo.input("throwable", "IllegalStateException");
        TestIo.output("exception", captor.getValue().getException());
        assertNotNull(captor.getValue().getException());
        assertTrue(captor.getValue().getException().contains("IllegalStateException"));

        doThrow(new RuntimeException("buffer down")).when(buffer).enqueueRuntime(any());
        assertDoesNotThrow(() -> appender.doAppend(error));
        appender.stop();
    }

    @Test
    void shouldReadHttpRequestAndMaskSensitiveHeaders() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/admin/users");
        when(request.getHeaderNames()).thenReturn(
                Collections.enumeration(List.of("Authorization", "X-Api-Token", "Cookie", "Client-Secret", "Accept")));
        when(request.getHeader("Authorization")).thenReturn("Bearer token");
        when(request.getHeader("X-Api-Token")).thenReturn("token-value");
        when(request.getHeader("Cookie")).thenReturn("session=1");
        when(request.getHeader("Client-Secret")).thenReturn("secret-value");
        when(request.getHeader("Accept")).thenReturn("application/json");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        TraceLogRequestRecord record = HttpRecordReader.read();
        TestIo.input("uri", "/api/admin/users");
        TestIo.output("headers", record.getHeaders());
        assertNotNull(record);
        assertEquals("/api/admin/users", record.getUri());
        assertEquals("***", record.getHeaders().get("Authorization"));
        assertEquals("***", record.getHeaders().get("X-Api-Token"));
        assertEquals("***", record.getHeaders().get("Cookie"));
        assertEquals("***", record.getHeaders().get("Client-Secret"));
        assertEquals("application/json", record.getHeaders().get("Accept"));
        assertFalse(record.getIsDubboRpc());
    }

    @Test
    void shouldReturnNullHttpRecordOutsideRequestContext() {
        TestIo.input("context", "none");
        TestIo.output("record", "null");
        assertNull(HttpRecordReader.read());
    }

    @Test
    void shouldReturnNullDubboRecordOutsideRpcContext() {
        TestIo.input("context", "none");
        TestIo.output("record", "null");
        assertNull(DubboRecordReader.read(mock(org.aspectj.lang.ProceedingJoinPoint.class)));
    }

}
