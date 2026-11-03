package com.drizzlepal.domains.audit.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

/** 归属地缓存条目（结果 + 绝对过期时刻，毫秒）。 */
public record IpLocationCacheEntryInfraPort(IpLocationResultInfraPort location, long expiresAt)
        implements InfrastructurePort {}
