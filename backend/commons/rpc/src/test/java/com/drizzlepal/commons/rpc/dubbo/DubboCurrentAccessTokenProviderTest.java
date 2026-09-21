package com.drizzlepal.commons.rpc.dubbo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

class DubboCurrentAccessTokenProviderTest {

    private final DubboCurrentAccessTokenProvider provider = new DubboCurrentAccessTokenProvider();

    @BeforeEach
    void setUp() {
        DubboAttachmentContext.clearProviderContext();
    }

    @AfterEach
    void tearDown() {
        DubboAttachmentContext.clearProviderContext();
    }

    @Test
    void getsHeaderFromServiceContextFirst() {
        DubboAttachmentContext.setServiceAuthorization("Bearer service-token");
        DubboAttachmentContext.setServerAuthorization("Bearer server-token");

        String header = provider.getAuthorizationHeader();

        TestIo.input("serviceContextHeader", "Bearer service-token");
        TestIo.output("header", header);
        assertEquals("Bearer service-token", header);
    }

    @Test
    void fallsBackToServerAttachment() {
        DubboAttachmentContext.clearProviderContext();
        DubboAttachmentContext.setServerAuthorization("Bearer server-token");

        String header = provider.getAuthorizationHeader();

        TestIo.input("serverAttachmentHeader", "Bearer server-token");
        TestIo.output("header", header);
        assertEquals("Bearer server-token", header);
    }

    @Test
    void returnsNullWhenNoHeaderPresent() {
        DubboAttachmentContext.clearProviderContext();
        String header = provider.getAuthorizationHeader();

        TestIo.input("header", (Object) null);
        TestIo.output("header", header);
        assertNull(header);
    }

}
