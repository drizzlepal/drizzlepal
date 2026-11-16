package com.drizzlepal.domains.audit.infrastructure.port;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * IP 归属地解析 HTTP 实现：与 tool 域 {@code ip-location} 工具同源（ip-api.com，lang=zh-CN）。
 *
 * <p>
 * 内存缓存（正 TTL 长期、负 TTL 短期）+ 容量上限防止膨胀；内网/回环/链路本地地址不外查；
 * 解析失败的 IP 短期负缓存，避免打爆免费接口限流（15 req/min）。任意异常静默降级为未知，
 * 不阻塞审计采集冲刷线程。
 * </p>
 */
@Component
@ConditionalOnProperty(name = "drizzlepal.audit.ip-location.mode", havingValue = "http")
public class IpLocationHttpInfraPort implements IpLocationInfraPort {

    /**
     * IP查询API模板
     */
    private static final String API_TEMPLATE = "http://ip-api.com/json/%s?fields=status,country,regionName,city&lang=zh-CN";

    /**
     * HTTP客户端
     */
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();

    /**
     * 请求超时时间
     */
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(3);

    /**
     * 正向缓存TTL（毫秒）
     */
    private static final long POSITIVE_TTL_MS = Duration.ofDays(30).toMillis();

    /**
     * 负向缓存TTL（毫秒）
     */
    private static final long NEGATIVE_TTL_MS = Duration.ofMinutes(10).toMillis();

    /**
     * 最大缓存容量
     */
    private static final int MAX_CACHE_SIZE = 100_000;

    /**
     * 解析开关（drizzlepal.audit.ip-location.enabled）
     */
    private final boolean enabled;

    /**
     * IP归属地缓存映射
     */
    private final ConcurrentHashMap<String, IpLocationCacheEntryInfraPort> cache = new ConcurrentHashMap<>();

    /**
     * 构造 IP 归属地解析实现。
     *
     * @param enabled
     *        解析开关（drizzlepal.audit.ip-location.enabled）
     */
    public IpLocationHttpInfraPort(@Value("${drizzlepal.audit.ip-location.enabled:true}") boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public IpLocationResultInfraPort resolve(String clientIp) {
        if (clientIp == null || clientIp.isBlank()) {
            return IpLocationResultInfraPort.unknown();
        }
        String ip = clientIp.trim();
        IpLocationCacheEntryInfraPort entry = cache.get(ip);
        if (entry != null && entry.getExpiresAt() > System.currentTimeMillis()) {
            return entry.getLocation();
        }
        IpLocationResultInfraPort location = enabled && isPublicAddress(ip) ? requestLocation(ip)
                : IpLocationResultInfraPort.unknown();
        cacheResult(ip, location);
        return location;
    }

    private IpLocationResultInfraPort requestLocation(String ip) {
        try {
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(API_TEMPLATE.formatted(ip)))
                    .timeout(REQUEST_TIMEOUT).GET().build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return IpLocationResultInfraPort.unknown();
            }
            return parse(response.body());
        } catch (Exception ex) {
            return IpLocationResultInfraPort.unknown();
        }
    }

    private IpLocationResultInfraPort parse(String body) {
        if (!"success".equalsIgnoreCase(extractString(body, "status"))) {
            return IpLocationResultInfraPort.unknown();
        }
        return new IpLocationResultInfraPort(extractString(body, "country"), extractString(body, "regionName"),
                extractString(body, "city"));
    }

    private void cacheResult(String ip, IpLocationResultInfraPort location) {
        if (cache.size() >= MAX_CACHE_SIZE) {
            cache.clear();
        }
        long ttl = location.getCountry() != null ? POSITIVE_TTL_MS : NEGATIVE_TTL_MS;
        cache.put(ip, new IpLocationCacheEntryInfraPort(location, System.currentTimeMillis() + ttl));
    }

    /** 内网/回环/链路本地/组播地址不做外网解析。 */
    private static boolean isPublicAddress(String ip) {
        try {
            InetAddress address = InetAddress.getByName(ip);
            return !address.isAnyLocalAddress() && !address.isLoopbackAddress() && !address.isLinkLocalAddress()
                    && !address.isSiteLocalAddress() && !address.isMulticastAddress();
        } catch (UnknownHostException ex) {
            return false;
        }
    }

    private static String extractString(String json, String key) {
        String pattern = "\"" + key + "\"\\s*:\\s*\"";
        int idx = json.indexOf(pattern);
        if (idx < 0) {
            return null;
        }
        int start = idx + pattern.length();
        int end = json.indexOf('"', start);
        if (end < 0) {
            return null;
        }
        String value = json.substring(start, end);
        return value.isEmpty() ? null : value;
    }
}
