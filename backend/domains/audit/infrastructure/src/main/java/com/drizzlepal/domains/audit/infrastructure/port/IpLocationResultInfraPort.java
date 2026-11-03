package com.drizzlepal.domains.audit.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

/**
 * IP 归属地解析结果（国家/省/市，各分项可为 null 表示未知）。
 */
public record IpLocationResultInfraPort(String country, String province, String city) implements InfrastructurePort {

    /** 构造未知归属地。 */
    public static IpLocationResultInfraPort unknown() {
        return new IpLocationResultInfraPort(null, null, null);
    }

    /** 是否解析出有效地域（任一分项非空即视为已知）。 */
    public boolean known() {
        return country != null || province != null || city != null;
    }
}
