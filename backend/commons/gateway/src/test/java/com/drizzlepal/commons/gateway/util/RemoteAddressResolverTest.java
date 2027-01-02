package com.drizzlepal.commons.gateway.util;

import java.net.InetSocketAddress;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;

import com.drizzlepal.commons.gateway.config.SpecHeaders;
import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RemoteAddressResolverTest {

    @Test
    void resolvesServletForwardedFirstHop() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SpecHeaders.CLIENT_IP, "1.2.3.4, 5.6.7.8");
        TestIo.input("forwarded", "1.2.3.4, 5.6.7.8");
        TestIo.output("ip", RemoteAddressResolver.resolve(request));
        assertEquals("1.2.3.4", RemoteAddressResolver.resolve(request));
    }

    @Test
    void resolvesServletRealIpWhenForwardedBlank() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SpecHeaders.CLIENT_IP, "  ");
        request.addHeader("X-Real-IP", "2.2.2.2");
        TestIo.input("realIp", "2.2.2.2");
        TestIo.output("ip", RemoteAddressResolver.resolve(request));
        assertEquals("2.2.2.2", RemoteAddressResolver.resolve(request));
    }

    @Test
    void resolvesServletRemoteAddrWhenHeadersAbsent() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("3.3.3.3");
        TestIo.input("remoteAddr", "3.3.3.3");
        TestIo.output("ip", RemoteAddressResolver.resolve(request));
        assertEquals("3.3.3.3", RemoteAddressResolver.resolve(request));
    }

    @Test
    void resolvesReactiveRemoteAddressAndEmptyFallback() {
        MockServerHttpRequest remote = MockServerHttpRequest.get("/x")
                .remoteAddress(new InetSocketAddress("9.9.9.9", 1234)).build();
        assertEquals("9.9.9.9", RemoteAddressResolver.resolve(remote));
        assertEquals("", RemoteAddressResolver.resolve(MockServerHttpRequest.get("/x").build()));
        TestIo.output("remoteIp", RemoteAddressResolver.resolve(remote));
        TestIo.output("emptyFallback", RemoteAddressResolver.resolve(MockServerHttpRequest.get("/x").build()));
    }

}
