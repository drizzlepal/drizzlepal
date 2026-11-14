package com.drizzlepal.commons.rpc.dubbo;

import java.io.IOException;

import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.service.GenericService;
import org.junit.jupiter.api.Test;

import rpcextra.BoomException;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DrizzlepalExceptionFilterExtraDomainServiceTest {

    private final DrizzlepalExceptionFilter filter = new DrizzlepalExceptionFilter();

    @SuppressWarnings("unchecked")
    private Invoker<Object> invoker(Class<?> api) {
        Invoker<Object> invoker = mock(Invoker.class);
        when(invoker.getInterface()).thenReturn((Class<Object>) api);
        return invoker;
    }

    private Invocation invocation(String method) {
        Invocation invocation = mock(Invocation.class);
        when(invocation.getMethodName()).thenReturn(method);
        when(invocation.getParameterTypes()).thenReturn(new Class<?>[0]);
        return invocation;
    }

    @Test
    void shouldIgnoreResponseWithoutException() {
        AppResponse response = new AppResponse("ok");
        TestIo.input("exception", "none");
        filter.onResponse(response, invoker(CallApi.class), invocation("call"));
        TestIo.output("exception", response.getException());
        assertNull(response.getException());
    }

    @Test
    void shouldSkipGenericServiceAndCheckedException() {
        AppResponse generic = new AppResponse(new BoomException("boom"));
        filter.onResponse(generic, invoker(GenericService.class), invocation("$invoke"));
        assertNotNull(generic.getException());

        AppResponse checked = new AppResponse(new IOException("io"));
        filter.onResponse(checked, invoker(CallApi.class), invocation("call"));
        TestIo.output("checkedPreserved", checked.getException().getClass().getSimpleName());
        assertInstanceOf(IOException.class, checked.getException());
    }

    @Test
    void shouldKeepDeclaredException() {
        AppResponse response = new AppResponse(new IOException("declared"));
        filter.onResponse(response, invoker(DeclaredApi.class), invocation("callWithThrows"));
        TestIo.output("declared", response.getException().getClass().getSimpleName());
        assertInstanceOf(IOException.class, response.getException());
    }

    @Test
    void shouldReturnWhenMethodNotFound() {
        AppResponse response = new AppResponse(new BoomException("missing"));
        filter.onResponse(response, invoker(CallApi.class), invocation("missingMethod"));
        TestIo.input("method", "missingMethod");
        TestIo.output("preserved", response.getException().getClass().getSimpleName());
        assertInstanceOf(BoomException.class, response.getException());
    }

    @Test
    void shouldRewriteUnknownRuntimeException() {
        AppResponse response = new AppResponse(new BoomException("rewrite"));
        filter.onResponse(response, invoker(DubboAttachmentContext.class), invocation("getClientTraceId"));
        TestIo.input("exception", "BoomException");
        TestIo.output("rewrittenClass", response.getException().getClass().getSimpleName());
        assertInstanceOf(RuntimeException.class, response.getException());
        assertFalse(response.getException() instanceof BoomException);
    }

    @Test
    void shouldReturnWhenCodeBaseMissing() {
        AppResponse response = new AppResponse(new BoomException("jdk-api"));
        filter.onResponse(response, invoker(java.util.List.class), invocation("size"));
        TestIo.output("preserved", response.getException().getClass().getSimpleName());
        assertInstanceOf(BoomException.class, response.getException());
    }

    @Test
    void shouldSwallowInternalFailureAndLogOnError() {
        org.apache.dubbo.rpc.Result broken = mock(org.apache.dubbo.rpc.Result.class);
        when(broken.hasException()).thenReturn(true);
        when(broken.getException()).thenThrow(new IllegalStateException("broken response"));
        filter.onResponse(broken, invoker(CallApi.class), invocation("call"));
        filter.onError(new IllegalStateException("rpc failed"), invoker(CallApi.class), invocation("call"));
        TestIo.input("exception", "broken");
        TestIo.output("survived", true);
        assertTrue(true);
    }

    interface CallApi {

        void call();

    }

    interface DeclaredApi {

        void callWithThrows() throws IOException;

    }

}
