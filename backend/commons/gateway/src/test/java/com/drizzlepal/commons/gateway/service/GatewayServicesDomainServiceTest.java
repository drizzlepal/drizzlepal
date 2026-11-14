package com.drizzlepal.commons.gateway.service;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.ReactiveHashOperations;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.script.RedisScript;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GatewayServicesDomainServiceTest {

    @SuppressWarnings("unchecked")
    @Test
    void shouldAcquireAndResetThroughRedisScript() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        when(redis.execute(any(RedisScript.class), anyList(), any(), any(), any())).thenReturn(1L);
        RateLimitService service = new RateLimitService(redis);
        TestIo.input("limit", 10);
        TestIo.output("acquired", service.tryAcquire("gateway:rl:ip:1", 10, 60));
        assertTrue(service.tryAcquire("gateway:rl:ip:1", 10, 60));
        when(redis.execute(any(RedisScript.class), anyList(), any(), any(), any())).thenReturn(0L);
        assertFalse(service.tryAcquire("gateway:rl:ip:1", 10, 60));
        service.reset("gateway:rl:ip:1");
        verify(redis).delete("gateway:rl:ip:1");
        assertEquals("gateway:rl:ip:1", service.buildKey("ip:1"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void shouldRecordAndCountTrafficStatistics() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        HashOperations<String, Object, Object> hash = mock(HashOperations.class);
        when(redis.opsForHash()).thenReturn(hash);
        when(hash.get(anyString(), any())).thenReturn("5");
        TrafficStatisticsService service = new TrafficStatisticsService(redis);
        TestIo.input("status", 200);
        service.record("GET", "/api/x", 200);
        TestIo.output("count", service.countInMinute("202601010000", "GET /api/x 200"));
        verify(hash).increment(anyString(), eq("GET /api/x 200"), eq(1L));
        verify(redis).expire(anyString(), eq(Duration.ofHours(2)));
        assertEquals(5L, service.countInMinute("202601010000", "GET /api/x 200"));
        when(hash.get(anyString(), any())).thenReturn(null);
        assertEquals(0L, service.countInMinute("202601010000", "GET /api/x 200"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void shouldAcquireReactiveRateLimit() {
        ReactiveStringRedisTemplate redis = mock(ReactiveStringRedisTemplate.class);
        when(redis.execute(any(RedisScript.class), anyList(), any(Object[].class))).thenReturn(Flux.just(1L));
        ReactiveRateLimitService service = new ReactiveRateLimitService(redis);
        TestIo.input("limit", 10);
        TestIo.output("acquired", service.tryAcquire("gateway:rl:ip:1", 10, 60).block());
        assertTrue(service.tryAcquire("gateway:rl:ip:1", 10, 60).block());
        when(redis.execute(any(RedisScript.class), anyList(), any(Object[].class))).thenReturn(Flux.just(0L));
        assertFalse(service.tryAcquire("gateway:rl:ip:1", 10, 60).block());
        assertEquals("gateway:rl:ip:1", service.buildKey("ip:1"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void shouldRecordReactiveTrafficStatistics() {
        ReactiveStringRedisTemplate redis = mock(ReactiveStringRedisTemplate.class);
        ReactiveHashOperations<String, Object, Object> hash = mock(ReactiveHashOperations.class);
        when(redis.opsForHash()).thenReturn(hash);
        when(hash.increment(anyString(), any(), anyLong())).thenReturn(Mono.just(1L));
        when(redis.expire(anyString(), any(Duration.class))).thenReturn(Mono.just(true));
        ReactiveTrafficStatisticsService service = new ReactiveTrafficStatisticsService(redis);
        TestIo.input("status", 200);
        TestIo.output("recorded", service.record("GET", "/api/x", 200).block());
        assertEquals(1L, service.record("GET", "/api/x", 200).block());
        verify(hash, atLeastOnce()).increment(anyString(), eq("GET /api/x 200"), eq(1L));
        verify(redis, atLeastOnce()).expire(anyString(), eq(Duration.ofHours(2)));
    }

}
