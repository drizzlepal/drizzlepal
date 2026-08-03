package com.drizzlepal.commons.filter.dubbo;

import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.security.AuthorizationHeaderUtils;
import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * {@link ContextPropagationDubboConsumerFilter} 测试：消费端调用前应写入
 * traceId/Authorization 附件，结束后清理。
 */
class ContextPropagationDubboConsumerFilterTest {

    @AfterEach
    void tearDown() {
        TraceId.clear();
        RequestContextHolder.resetRequestAttributes();
        RpcContext.removeClientAttachment();
    }

    @Test
    void shouldPropagateTraceIdAndAuthorization() {
        TraceId.put("trace-1");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AuthorizationHeaderUtils.HTTP_HEADER, "Bearer token-1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        ContextPropagationDubboConsumerFilter filter = new ContextPropagationDubboConsumerFilter();

        @SuppressWarnings("unchecked")
        Invoker<Object> invoker = mock(Invoker.class);
        Invocation invocation = mock(Invocation.class);
        when(invoker.invoke(invocation)).thenAnswer(invocationOnMock -> {
            TestIo.output("traceAttachmentInside", RpcContext.getClientAttachment().getAttachment(TraceId.HTTP_HEADER));
            TestIo.output("authorizationInside",
                    RpcContext.getClientAttachment().getAttachment(AuthorizationHeaderUtils.HTTP_HEADER));
            return new AppResponse("ok");
        });

        Result result = filter.invoke(invoker, invocation);

        TestIo.input("traceId", "trace-1");
        TestIo.input("authorization", "Bearer token-1");
        TestIo.output("result", result.getValue());
        TestIo.output("traceAttachmentAfter", RpcContext.getClientAttachment().getAttachment(TraceId.HTTP_HEADER));
        TestIo.output("authorizationAfter",
                RpcContext.getClientAttachment().getAttachment(AuthorizationHeaderUtils.HTTP_HEADER));
        assertEquals("ok", result.getValue());
        assertNull(RpcContext.getClientAttachment().getAttachment(TraceId.HTTP_HEADER));
        assertNull(RpcContext.getClientAttachment().getAttachment(AuthorizationHeaderUtils.HTTP_HEADER));
    }

    @Test
    void shouldGenerateTraceIdWhenAbsent() {
        ContextPropagationDubboConsumerFilter filter = new ContextPropagationDubboConsumerFilter();

        @SuppressWarnings("unchecked")
        Invoker<Object> invoker = mock(Invoker.class);
        Invocation invocation = mock(Invocation.class);
        when(invoker.invoke(invocation)).thenAnswer(invocationOnMock -> {
            String traceId = RpcContext.getClientAttachment().getAttachment(TraceId.HTTP_HEADER);
            TestIo.output("traceAttachmentInside", traceId);
            assertNotNull(traceId);
            assertEquals(32, traceId.length());
            return new AppResponse("ok");
        });

        Result result = filter.invoke(invoker, invocation);

        TestIo.input("traceId", (Object) null);
        TestIo.output("result", result.getValue());
        assertEquals("ok", result.getValue());
    }

}
