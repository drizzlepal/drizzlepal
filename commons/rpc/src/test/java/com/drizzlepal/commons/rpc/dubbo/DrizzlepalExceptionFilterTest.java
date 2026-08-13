package com.drizzlepal.commons.rpc.dubbo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

class DrizzlepalExceptionFilterTest {

    private final DrizzlepalExceptionFilter filter = new DrizzlepalExceptionFilter();

    @Test
    void keepsDrizzlepalBusinessException() {
        TestDrizzlepalException exception = new TestDrizzlepalException("当前用户不存在或访问令牌无效");
        AppResponse response = new AppResponse(exception);
        @SuppressWarnings("unchecked")
        Invoker<Object> invoker = mock(Invoker.class);
        Invocation invocation = mock(Invocation.class);
        when(invoker.getInterface()).thenReturn((Class<Object>) (Class<?>) TestApi.class);
        when(invocation.getMethodName()).thenReturn("call");
        when(invocation.getParameterTypes()).thenReturn(new Class<?>[0]);

        filter.onResponse(response, invoker, invocation);

        TestIo.input("exception", exception.getClass().getSimpleName());
        TestIo.output("preservedClass", response.getException().getClass().getSimpleName());
        assertSame(exception, response.getException());
    }

    @Test
    void keepsJdkRuntimeException() {
        IllegalStateException exception = new IllegalStateException("boom");
        AppResponse response = new AppResponse(exception);
        @SuppressWarnings("unchecked")
        Invoker<Object> invoker = mock(Invoker.class);
        Invocation invocation = mock(Invocation.class);
        when(invoker.getInterface()).thenReturn((Class<Object>) (Class<?>) TestApi.class);
        when(invocation.getMethodName()).thenReturn("call");
        when(invocation.getParameterTypes()).thenReturn(new Class<?>[0]);

        filter.onResponse(response, invoker, invocation);

        TestIo.input("exception", exception.getClass().getSimpleName());
        TestIo.output("preservedClass", response.getException().getClass().getSimpleName());
        assertSame(exception, response.getException());
    }

    interface TestApi {

        void call();

    }

    static class TestDrizzlepalException extends RuntimeException {

        TestDrizzlepalException(String message) {
            super(message);
        }

    }

}
