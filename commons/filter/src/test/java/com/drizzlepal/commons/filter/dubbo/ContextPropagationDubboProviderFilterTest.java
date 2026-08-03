package com.drizzlepal.commons.filter.dubbo;

import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * {@link ContextPropagationDubboProviderFilter} 测试：提供端调用前应恢复
 * traceId/Authorization，结束后恢复现场。
 */
class ContextPropagationDubboProviderFilterTest {

    @AfterEach
    void tearDown() {
        TraceId.clear();
    }

    @Test
    void shouldRestoreAttachmentsIntoCurrentThread() {
        ContextPropagationDubboProviderFilter filter = new ContextPropagationDubboProviderFilter();
        TraceId.put("before-trace");

        @SuppressWarnings("unchecked")
        Invoker<Object> invoker = mock(Invoker.class);
        Invocation invocation = mock(Invocation.class);
        when(invocation.getAttachment(TraceId.HTTP_HEADER)).thenReturn("incoming-trace");
        when(invoker.invoke(invocation)).thenAnswer(invocationOnMock -> {
            TestIo.output("traceInside", TraceId.get());
            return new AppResponse("ok");
        });

        Result result = filter.invoke(invoker, invocation);

        TestIo.input("traceAttachment", "incoming-trace");
        TestIo.output("result", result.getValue());
        TestIo.output("traceAfter", TraceId.get());
        assertEquals("ok", result.getValue());
        assertEquals("before-trace", TraceId.get());
    }

    @Test
    void shouldGenerateTraceIdWhenAttachmentAbsent() {
        ContextPropagationDubboProviderFilter filter = new ContextPropagationDubboProviderFilter();

        @SuppressWarnings("unchecked")
        Invoker<Object> invoker = mock(Invoker.class);
        Invocation invocation = mock(Invocation.class);
        when(invoker.invoke(invocation)).thenAnswer(invocationOnMock -> {
            String traceId = TraceId.get();
            TestIo.output("traceInside", traceId);
            assertNotNull(traceId);
            assertEquals(32, traceId.length());
            return new AppResponse("ok");
        });

        Result result = filter.invoke(invoker, invocation);

        TestIo.input("traceAttachment", (Object) null);
        TestIo.output("result", result.getValue());
        assertEquals("ok", result.getValue());
        assertNull(TraceId.get());
    }

}
