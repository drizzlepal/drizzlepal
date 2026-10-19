package com.drizzlepal.commons.rpc.dubbo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

class ContextPropagationDubboProviderFilterTest {

    private final ContextPropagationDubboProviderFilter filter = new ContextPropagationDubboProviderFilter();

    @AfterEach
    void tearDown() {
        DubboAttachmentContext.clearProviderContext();
    }

    @Test
    void bindsAuthorizationToRpcContextDuringInvocation() {
        @SuppressWarnings("unchecked")
        Invoker<Object> invoker = mock(Invoker.class);
        Invocation invocation = mock(Invocation.class);
        when(invoker.getInterface()).thenReturn((Class<Object>) (Class<?>) TestApi.class);
        when(invocation.getMethodName()).thenReturn("call");
        when(invocation.getObjectAttachment(DubboAttachmentContext.ATTACHMENT_KEY))
                .thenReturn(Map.of(DubboAttachmentContext.AUTHORIZATION_KEY, "Bearer provider-token",
                        DubboAttachmentContext.TRACE_ID_KEY, "trace-1"));
        when(invoker.invoke(invocation)).thenAnswer(answer -> {
            TestIo.output("serviceContextHeader", DubboAttachmentContext.getServiceAuthorization());
            TestIo.output("serverAttachmentHeader", DubboAttachmentContext.getServerAuthorization());
            return new AppResponse("ok");
        });

        Result result = filter.invoke(invoker, invocation);

        TestIo.input("authorization", "Bearer provider-token");
        TestIo.output("result", result.getValue());
        assertEquals("ok", result.getValue());
        assertNull(DubboAttachmentContext.getServiceAuthorization());
        assertNull(DubboAttachmentContext.getServerAuthorization());
    }

    interface TestApi {

        String call();

    }

}
