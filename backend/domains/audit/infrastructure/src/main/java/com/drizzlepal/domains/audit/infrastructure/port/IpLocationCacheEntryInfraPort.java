package com.drizzlepal.domains.audit.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * IP 归属地缓存条目：结果 + 过期时刻。
 */
@AllArgsConstructor
@Data
public class IpLocationCacheEntryInfraPort implements InfrastructurePort {

    /** IP 归属地查询结果。 */
    IpLocationResultInfraPort location;

    /** 缓存条目过期时刻（毫秒时间戳）。 */
    long expiresAt;

}
