package com.drizzlepal.domains.audit.infrastructure.port;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/**
 * {@link IpLocationOfflineInfraPort} 单元测试：验证映射、开关、缓存与降级行为。底层解析逻辑
 * 由 commons/geoip {@code GeoIpResolver} 负责（已在对应单测中覆盖真实命中），本测试聚焦端口层。
 */
class IpLocationOfflineInfraPortTest {

    @Test
    void resolve_null_shouldReturnUnknown() {
        IpLocationOfflineInfraPort port = new IpLocationOfflineInfraPort(true);

        TestIo.input("clientIp", "null");

        IpLocationResultInfraPort result = port.resolve(null);

        TestIo.output("country", result.getCountry());
        assertUnknown(result);
    }

    @Test
    void resolve_blank_shouldReturnUnknown() {
        IpLocationOfflineInfraPort port = new IpLocationOfflineInfraPort(true);

        TestIo.input("clientIp", "blank");

        IpLocationResultInfraPort result = port.resolve("   ");

        TestIo.output("country", result.getCountry());
        assertUnknown(result);
    }

    @Test
    void resolve_privateIp_shouldReturnUnknown() {
        IpLocationOfflineInfraPort port = new IpLocationOfflineInfraPort(true);

        TestIo.input("clientIp", "10.0.0.1");

        IpLocationResultInfraPort result = port.resolve("10.0.0.1");

        TestIo.output("country", result.getCountry());
        assertUnknown(result);
    }

    @Test
    void resolve_disabled_shouldReturnUnknown() {
        IpLocationOfflineInfraPort port = new IpLocationOfflineInfraPort(false);

        TestIo.input("clientIp", "114.114.114.114");
        TestIo.input("enabled", false);

        IpLocationResultInfraPort result = port.resolve("114.114.114.114");

        TestIo.output("country", result.getCountry());
        assertUnknown(result);
    }

    @Test
    void resolve_chinaIp_shouldReturnCountryProvince() {
        IpLocationOfflineInfraPort port = new IpLocationOfflineInfraPort(true);

        TestIo.input("clientIp", "114.114.114.114");

        IpLocationResultInfraPort result = port.resolve("114.114.114.114");

        TestIo.output("country", result.getCountry());
        TestIo.output("province", result.getProvince());
        TestIo.output("city", result.getCity());
        org.junit.jupiter.api.Assertions.assertNotNull(result.getCountry(), "中国 IP 应命中国家");
        org.junit.jupiter.api.Assertions.assertNotNull(result.getProvince(), "中国 IP 应命中省份");
    }

    @Test
    void resolve_cached_secondCallReturnsSame() {
        IpLocationOfflineInfraPort port = new IpLocationOfflineInfraPort(true);

        IpLocationResultInfraPort first = port.resolve("114.114.114.114");
        IpLocationResultInfraPort second = port.resolve("114.114.114.114");

        TestIo.input("clientIp", "114.114.114.114");
        TestIo.output("firstCountry", first.getCountry());
        TestIo.output("secondCountry", second.getCountry());
        org.junit.jupiter.api.Assertions.assertEquals(first.getCountry(), second.getCountry());
    }

    private static void assertUnknown(IpLocationResultInfraPort result) {
        org.junit.jupiter.api.Assertions.assertNull(result.getCountry());
        org.junit.jupiter.api.Assertions.assertNull(result.getProvince());
        org.junit.jupiter.api.Assertions.assertNull(result.getCity());
    }
}
