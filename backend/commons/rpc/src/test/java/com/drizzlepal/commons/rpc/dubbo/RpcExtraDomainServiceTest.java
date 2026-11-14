package com.drizzlepal.commons.rpc.dubbo;

import java.util.Map;

import org.apache.dubbo.config.ServiceConfig;
import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.drizzlepal.commons.rpc.spring.RpcAutoConfiguration;
import com.drizzlepal.commons.security.AuthorizationHeaderUtils;

import jakarta.servlet.http.HttpServletRequest;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RpcExtraDomainServiceTest {

    @AfterEach
    void clearContext() {
        RequestContextHolder.resetRequestAttributes();
        DubboAttachmentContext.clearClientContext();
        DubboAttachmentContext.clearProviderContext();
    }

    @SuppressWarnings("unchecked")
    private Invoker<Object> invoker() {
        return mock(Invoker.class);
    }

    @Test
    void shouldPropagateAuthorizationFromServletRequest() {
        ContextPropagationDubboConsumerFilter filter = new ContextPropagationDubboConsumerFilter();
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader(AuthorizationHeaderUtils.HTTP_HEADER)).thenReturn("Bearer consumer-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        Invoker<Object> invoker = invoker();
        Invocation invocation = mock(Invocation.class);
        when(invoker.invoke(invocation)).thenAnswer(answer -> {
            TestIo.output("clientAuthorization", DubboAttachmentContext.getClientAuthorization());
            assertEquals("Bearer consumer-token", DubboAttachmentContext.getClientAuthorization());
            assertNotNull(DubboAttachmentContext.getClientTraceId());
            return new AppResponse("ok");
        });
        TestIo.input("authorization", "Bearer consumer-token");
        Result result = filter.invoke(invoker, invocation);
        TestIo.output("result", result.getValue());
        assertEquals("ok", result.getValue());
        assertNull(DubboAttachmentContext.getClientAuthorization());
    }

    @Test
    void shouldFallbackToServerAuthorizationWithoutServletRequest() {
        ContextPropagationDubboConsumerFilter filter = new ContextPropagationDubboConsumerFilter();
        DubboAttachmentContext.setServerAuthorization("Bearer server-token");
        Invoker<Object> invoker = invoker();
        Invocation invocation = mock(Invocation.class);
        when(invoker.invoke(invocation)).thenAnswer(answer -> {
            TestIo.output("clientAuthorization", DubboAttachmentContext.getClientAuthorization());
            assertEquals("Bearer server-token", DubboAttachmentContext.getClientAuthorization());
            return new AppResponse("ok");
        });
        filter.invoke(invoker, invocation);
        assertNull(DubboAttachmentContext.getClientAuthorization());
    }

    @Test
    void shouldIgnoreBlankAuthorizationFromServletRequest() {
        ContextPropagationDubboConsumerFilter filter = new ContextPropagationDubboConsumerFilter();
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader(AuthorizationHeaderUtils.HTTP_HEADER)).thenReturn(null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        Invoker<Object> invoker = invoker();
        Invocation invocation = mock(Invocation.class);
        when(invoker.invoke(invocation)).thenAnswer(answer -> {
            TestIo.output("clientAuthorization", DubboAttachmentContext.getClientAuthorization());
            assertNull(DubboAttachmentContext.getClientAuthorization());
            return new AppResponse("ok");
        });
        filter.invoke(invoker, invocation);
    }

    @Test
    void shouldRoundTripAttachmentContext() {
        DubboAttachmentContext.setClientTraceId("trace-1");
        DubboAttachmentContext.setClientAuthorization("Bearer x");
        TestIo.input("traceId", "trace-1");
        TestIo.output("traceId", DubboAttachmentContext.getClientTraceId());
        assertEquals("trace-1", DubboAttachmentContext.getClientTraceId());
        assertEquals("Bearer x", DubboAttachmentContext.getClientAuthorization());
        DubboAttachmentContext.setClientTraceId(" ");
        assertNull(DubboAttachmentContext.getClientTraceId());

        DubboAttachmentContext.setServiceAuthorization("Bearer service");
        DubboAttachmentContext.setServerAuthorization("Bearer server");
        assertEquals("Bearer service", DubboAttachmentContext.getServiceAuthorization());
        assertEquals("Bearer server", DubboAttachmentContext.getServerAuthorization());

        Invocation invocation = mock(Invocation.class);
        when(invocation.getObjectAttachment(DubboAttachmentContext.ATTACHMENT_KEY))
                .thenReturn(Map.of(DubboAttachmentContext.TRACE_ID_KEY, "trace-2",
                        DubboAttachmentContext.AUTHORIZATION_KEY, "Bearer inv"));
        assertEquals("trace-2", DubboAttachmentContext.getInvocationTraceId(invocation));
        assertEquals("Bearer inv", DubboAttachmentContext.getInvocationAuthorization(invocation));

        Invocation weird = mock(Invocation.class);
        when(weird.getObjectAttachment(DubboAttachmentContext.ATTACHMENT_KEY))
                .thenReturn(Map.of(1, "x", "traceId", 2));
        assertNull(DubboAttachmentContext.getInvocationTraceId(weird));
    }

    @Test
    void shouldGenerateTraceIdAndSkipBlankAuthorizationInProvider() {
        ContextPropagationDubboProviderFilter filter = new ContextPropagationDubboProviderFilter();
        Invoker<Object> invoker = invoker();
        Invocation invocation = mock(Invocation.class);
        when(invocation.getObjectAttachment(DubboAttachmentContext.ATTACHMENT_KEY))
                .thenReturn(Map.of(DubboAttachmentContext.AUTHORIZATION_KEY, " "));
        when(invoker.invoke(invocation)).thenAnswer(answer -> {
            TestIo.output("serviceAuthorization", DubboAttachmentContext.getServiceAuthorization());
            assertNull(DubboAttachmentContext.getServiceAuthorization());
            return new AppResponse("ok");
        });
        TestIo.input("authorization", "blank");
        Result result = filter.invoke(invoker, invocation);
        TestIo.output("result", result.getValue());
        assertEquals("ok", result.getValue());
    }

    @Test
    void shouldCustomizeFilterChainVariants() {
        Object postProcessor = new RpcAutoConfiguration().drizzlepalDubboFilterBeanPostProcessor();
        org.springframework.beans.factory.config.BeanPostProcessor processor =
                (org.springframework.beans.factory.config.BeanPostProcessor) postProcessor;
        Object plainBean = new Object();
        TestIo.input("bean", "plain");
        TestIo.output("plain", processor.postProcessAfterInitialization(plainBean, "plain"));
        assertSame(plainBean, processor.postProcessAfterInitialization(plainBean, "plain"));

        ServiceConfig<Object> existing = new ServiceConfig<>();
        existing.setFilter("custom");
        processor.postProcessAfterInitialization(existing, "existing");
        assertEquals("custom,drizzlepalExceptionFilter,-exception", existing.getFilter());

        ServiceConfig<Object> already = new ServiceConfig<>();
        already.setFilter("-exception,drizzlepalExceptionFilter");
        processor.postProcessAfterInitialization(already, "already");
        assertEquals("-exception,drizzlepalExceptionFilter", already.getFilter());

        ServiceConfig<Object> blank = new ServiceConfig<>();
        blank.setFilter(" ");
        processor.postProcessAfterInitialization(blank, "blank");
        assertEquals("-exception,drizzlepalExceptionFilter", blank.getFilter());
    }

}
