package com.drizzlepal.commons.geoip;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * IP 归属地解析结果（国家/省/市）。未知归属用 {@link #unknown()} 表达，三字段均为 null。
 */
@AllArgsConstructor
@Data
public class GeoIpResult {

    /** 国家。 */
    String country;

    /** 省份。 */
    String province;

    /** 城市。 */
    String city;

    /** 未知归属地结果。 */
    public static GeoIpResult unknown() {
        return new GeoIpResult(null, null, null);
    }
}
