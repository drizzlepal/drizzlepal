package com.drizzlepal.domains.audit.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * IP 归属地查询结果。
 */
@AllArgsConstructor
@Data
public class IpLocationResultInfraPort implements InfrastructurePort {

    /** 国家。 */
    String country;

    /** 省份。 */
    String province;

    /** 城市。 */
    String city;

    /** 未知归属地结果。 */
    public static IpLocationResultInfraPort unknown() {
        return new IpLocationResultInfraPort(null, null, null);
    }

}
