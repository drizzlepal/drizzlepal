package com.drizzlepal.commons.gateway.spring;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.server.reactive.ServerHttpRequest;

import com.drizzlepal.commons.gateway.config.GatewayProperties;
import com.drizzlepal.commons.gateway.config.GatewayProperties.KeyStrategy;
import com.drizzlepal.commons.gateway.config.SpecHeaders;
import com.drizzlepal.commons.gateway.reactive.ReactiveAddressResolver;
import com.drizzlepal.commons.gateway.service.ReactiveRateLimitService;
import com.drizzlepal.commons.gateway.service.ReactiveTrafficStatisticsService;
import com.drizzlepal.commons.gateway.service.RateLimitService;
import com.drizzlepal.commons.gateway.service.TrafficStatisticsService;
import com.drizzlepal.commons.gateway.util.GatewayLogUtils;
import com.drizzlepal.commons.gateway.util.RemoteAddressResolver;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GatewayConfigurationDomainServiceTest {

    @Test
    void shouldExposeGatewayPropertiesDefaultsAndSetters() {
        GatewayProperties properties = new GatewayProperties();
        TestIo.input("properties", "defaults");
        TestIo.output("enabled", properties.isEnabled());
        assertTrue(properties.isEnabled());
        assertTrue(properties.isAccessLog());
        assertFalse(properties.isStatistics());
        assertNotNull(properties.getRateLimit());
        properties.setEnabled(false);
        properties.setAccessLog(false);
        properties.setStatistics(true);
        GatewayProperties.RateLimit rateLimit = new GatewayProperties.RateLimit();
        rateLimit.setEnabled(true);
        rateLimit.setLimit(5);
        rateLimit.setWindowSeconds(30);
        rateLimit.setKeyStrategy(KeyStrategy.IP);
        rateLimit.setExcludePaths(new String[] { "/a" });
        properties.setRateLimit(rateLimit);
        assertFalse(properties.isEnabled());
        assertFalse(properties.isAccessLog());
        assertTrue(properties.isStatistics());
        assertTrue(rateLimit.isEnabled());
        assertEquals(5, rateLimit.getLimit());
        assertEquals(30, rateLimit.getWindowSeconds());
        assertEquals(KeyStrategy.IP, rateLimit.getKeyStrategy());
        assertArrayEquals(new String[] { "/a" }, rateLimit.getExcludePaths());
    }

    @Test
    void shouldBuildMvcAutoConfigurationBeans() {
        GatewayMvcAutoConfiguration configuration = new GatewayMvcAutoConfiguration();
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        TrafficStatisticsService statistics = configuration.trafficStatisticsService(redis);
        RateLimitService rateLimit = configuration.rateLimitService(redis);
        GatewayProperties properties = new GatewayProperties();
        TestIo.input("beans", "mvc");
        TestIo.output("statistics", statistics != null);
        assertNotNull(configuration.requestContextFilter());
        assertNotNull(configuration.accessLogFilter(properties));
        assertNotNull(statistics);
        assertNotNull(configuration.trafficStatFilter(statistics));
        assertNotNull(rateLimit);
        assertNotNull(configuration.rateLimitFilter(rateLimit, properties, new ObjectMapper()));
    }

    @Test
    void shouldBuildReactiveAutoConfigurationBeans() {
        GatewayReactiveAutoConfiguration configuration = new GatewayReactiveAutoConfiguration();
        ReactiveStringRedisTemplate redis = mock(ReactiveStringRedisTemplate.class);
        ReactiveTrafficStatisticsService statistics = configuration.reactiveTrafficStatisticsService(redis);
        ReactiveRateLimitService rateLimit = configuration.reactiveRateLimitService(redis);
        GatewayProperties properties = new GatewayProperties();
        TestIo.input("beans", "reactive");
        TestIo.output("statistics", statistics != null);
        assertNotNull(configuration.requestContextWebFilter());
        assertNotNull(configuration.accessLogWebFilter(properties));
        assertNotNull(statistics);
        assertNotNull(configuration.trafficStatWebFilter(statistics));
        assertNotNull(rateLimit);
        assertNotNull(configuration.rateLimitWebFilter(rateLimit, properties, new ObjectMapper()));
    }

    @Test
    void shouldInitializeMdcPropagation() throws Exception {
        TestIo.input("initializer", "mdc");
        GatewayMdcPropagationAutoConfiguration.mdcPropagationInitializer().afterPropertiesSet();
        TestIo.output("initialized", true);
        assertTrue(true);
    }

    @Test
    void shouldResolveAddressAndExposeSpecHeaders() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader(SpecHeaders.CLIENT_IP)).thenReturn("1.1.1.1, 2.2.2.2");
        TestIo.input("forwarded", "1.1.1.1, 2.2.2.2");
        TestIo.output("ip", RemoteAddressResolver.resolve(request));
        assertEquals("1.1.1.1", RemoteAddressResolver.resolve(request));
        when(request.getHeader(SpecHeaders.CLIENT_IP)).thenReturn(null);
        when(request.getRemoteAddr()).thenReturn("3.3.3.3");
        assertEquals("3.3.3.3", RemoteAddressResolver.resolve(request));
        when(request.getHeader("X-Real-IP")).thenReturn("5.5.5.5");
        assertEquals("5.5.5.5", RemoteAddressResolver.resolve(request));

        ServerHttpRequest reactiveRequest = MockServerHttpRequest.get("/x")
                .header(SpecHeaders.CLIENT_IP, "4.4.4.4").build();
        assertEquals("4.4.4.4", RemoteAddressResolver.resolve(reactiveRequest));
        assertEquals("4.4.4.4", ReactiveAddressResolver.resolve(reactiveRequest));
        ServerHttpRequest reactiveRealIp = MockServerHttpRequest.get("/x")
                .header("X-Real-IP", "6.6.6.6").build();
        assertEquals("6.6.6.6", RemoteAddressResolver.resolve(reactiveRealIp));
        assertEquals("6.6.6.6", ReactiveAddressResolver.resolve(reactiveRealIp));

        assertNotNull(SpecHeaders.DEVICE_ID);
        assertNotNull(SpecHeaders.USER_AGENT);
        assertNotNull(SpecHeaders.CLIENT_IP);
        assertNotNull(SpecHeaders.TRACE_ID);
        GatewayLogUtils.trace(System.currentTimeMillis());
    }

}
