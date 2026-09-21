package com.drizzlepal.commons.gateway.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.InetSocketAddress;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

import com.drizzlepal.commons.test.TestIo;

class ReactiveAddressResolverTest {

    @Test
    void resolvesFromForwardedHeader() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/test")
                .header("X-Forwarded-For", "1.2.3.4, 10.0.0.1").build();

        String resolved = ReactiveAddressResolver.resolve(request);

        TestIo.input("forwardedFor", "1.2.3.4, 10.0.0.1");
        TestIo.output("resolvedIp", resolved);
        assertEquals("1.2.3.4", resolved);
    }

    @Test
    void resolvesFromRemoteAddress() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/test")
                .remoteAddress(new InetSocketAddress("192.168.1.1", 8080)).build();

        String resolved = ReactiveAddressResolver.resolve(request);

        TestIo.input("remoteAddress", "192.168.1.1");
        TestIo.output("resolvedIp", resolved);
        assertEquals("192.168.1.1", resolved);
    }

    @Test
    void prefersForwardedHeaderOverRemoteAddress() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/test").header("X-Forwarded-For", "10.0.0.9")
                .remoteAddress(new InetSocketAddress("192.168.1.1", 8080)).build();

        String resolved = ReactiveAddressResolver.resolve(request);

        TestIo.input("forwardedFor", "10.0.0.9");
        TestIo.input("remoteAddress", "192.168.1.1");
        TestIo.output("resolvedIp", resolved);
        assertEquals("10.0.0.9", resolved);
    }

    @Test
    void handlesBlankForwardedHeader() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/test").header("X-Forwarded-For", "  ")
                .remoteAddress(new InetSocketAddress("192.168.1.1", 8080)).build();

        String resolved = ReactiveAddressResolver.resolve(request);

        TestIo.input("forwardedFor", "  ");
        TestIo.output("resolvedIp", resolved);
        assertEquals("192.168.1.1", resolved);
    }

}
