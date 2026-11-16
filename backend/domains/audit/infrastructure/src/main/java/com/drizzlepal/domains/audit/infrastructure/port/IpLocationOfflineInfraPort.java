package com.drizzlepal.domains.audit.infrastructure.port;

import java.util.concurrent.ConcurrentHashMap;

import com.drizzlepal.commons.geoip.GeoIpResolver;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * IP 归属地解析离线实现：委托 {@link GeoIpResolver}（国内 ip2region + 国外 MaxMind GeoLite2）完成解析。
 *
 * <p>
 * 全程零公网依赖：离线库数据文件由 commons/geoip 随制品打包，本实现不发起任何外部请求。
 * 内网/回环/链路本地地址不解析，直接返回 {@code unknown()}。复用内存缓存（正 TTL 长期、负 TTL
 * 短期）+ 容量上限，同一 IP 只解析一次。
 * </p>
 *
 * <p>
 * 与 {@code IpLocationHttpInfraPort} 互斥激活：默认 mode=offline（matchIfMissing=true），
 * 仅当显式配置 {@code drizzlepal.audit.ip-location.mode=http} 时才启用在线实现。
 * </p>
 */
@ConditionalOnProperty(name = "drizzlepal.audit.ip-location.mode", havingValue = "offline", matchIfMissing = true)
@Component
public class IpLocationOfflineInfraPort implements IpLocationInfraPort {

    /** 正向缓存 TTL（毫秒）。 */
    private static final long POSITIVE_TTL_MS = 30L * 24 * 60 * 60 * 1000;

    /** 负向缓存 TTL（毫秒）。 */
    private static final long NEGATIVE_TTL_MS = 10L * 60 * 1000;

    /** 最大缓存容量。 */
    private static final int MAX_CACHE_SIZE = 100_000;

    /** 解析开关（drizzlepal.audit.ip-location.enabled）。 */
    private final boolean enabled;

    /** IP 归属地缓存映射：IP → 结果+过期时刻。 */
    private final ConcurrentHashMap<String, IpLocationCacheEntryInfraPort> cache = new ConcurrentHashMap<>();

    /**
     * 构造离线解析实现。
     *
     * @param enabled 解析开关（drizzlepal.audit.ip-location.enabled）
     */
    public IpLocationOfflineInfraPort(@Value("${drizzlepal.audit.ip-location.enabled:true}") boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public IpLocationResultInfraPort resolve(String clientIp) {
        if (clientIp == null || clientIp.isBlank()) {
            return IpLocationResultInfraPort.unknown();
        }
        String ip = clientIp.trim();
        IpLocationCacheEntryInfraPort cached = cache.get(ip);
        if (cached != null && cached.getExpiresAt() > System.currentTimeMillis()) {
            return cached.getLocation();
        }
        IpLocationResultInfraPort location = enabled ? toResult(GeoIpResolver.resolve(ip))
                : IpLocationResultInfraPort.unknown();
        cacheResult(ip, location);
        return location;
    }

    private static IpLocationResultInfraPort toResult(com.drizzlepal.commons.geoip.GeoIpResult result) {
        if (result == null || result.getCountry() == null) {
            return IpLocationResultInfraPort.unknown();
        }
        return new IpLocationResultInfraPort(result.getCountry(), result.getProvince(), result.getCity());
    }

    private void cacheResult(String ip, IpLocationResultInfraPort location) {
        if (cache.size() >= MAX_CACHE_SIZE) {
            cache.clear();
        }
        long ttl = location.getCountry() != null ? POSITIVE_TTL_MS : NEGATIVE_TTL_MS;
        cache.put(ip, new IpLocationCacheEntryInfraPort(location, System.currentTimeMillis() + ttl));
    }
}
