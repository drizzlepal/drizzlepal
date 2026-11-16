package com.drizzlepal.commons.geoip;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/**
 * {@link GeoIpResolver} 单元测试：验证离线双库解析真实命中（国内 ip2region、国外 GeoLite2）、
 * 内网不回退、畸形输入安全。数据文件随模块打包，测试即离线（不依赖公网）。
 */
class GeoIpResolverTest {

    @Test
    void resolve_chinaIp_shouldHitIp2regionProvinceCity() {
        TestIo.input("clientIp", "114.114.114.114");

        GeoIpResult result = GeoIpResolver.resolve("114.114.114.114");

        TestIo.output("country", result.getCountry());
        TestIo.output("province", result.getProvince());
        TestIo.output("city", result.getCity());
        org.junit.jupiter.api.Assertions.assertNotNull(result.getCountry(), "中国 IP 应命中国家");
        assertChina(result.getCountry());
        org.junit.jupiter.api.Assertions.assertNotNull(result.getProvince(), "中国 IP 应命中省份");
    }

    @Test
    void resolve_foreignIp_shouldHitGeoliteCountry() {
        TestIo.input("clientIp", "8.8.8.8");

        GeoIpResult result = GeoIpResolver.resolve("8.8.8.8");

        TestIo.output("country", result.getCountry());
        TestIo.output("province", result.getProvince());
        TestIo.output("city", result.getCity());
        org.junit.jupiter.api.Assertions.assertNotNull(result.getCountry(), "国外 IP 应命中国家");
        // 国外 IP 不要求省/市（GeoLite2-Country 仅国家）
    }

    @Test
    void resolve_secondForeignIp_shouldAlsoHitGeolite() {
        TestIo.input("clientIp", "1.1.1.1");

        GeoIpResult result = GeoIpResolver.resolve("1.1.1.1");

        TestIo.output("country", result.getCountry());
        org.junit.jupiter.api.Assertions.assertNotNull(result.getCountry());
    }

    @Test
    void resolve_repeatCall_shouldUseCachedSearcherAndReturn() {
        TestIo.input("clientIp", "223.5.5.5");

        GeoIpResult first = GeoIpResolver.resolve("223.5.5.5");
        GeoIpResult second = GeoIpResolver.resolve("223.5.5.5");

        TestIo.output("firstCountry", first.getCountry());
        TestIo.output("secondCountry", second.getCountry());
        // 双调用命中缓存的 searcher，仍应一致命中
        org.junit.jupiter.api.Assertions.assertNotNull(first.getCountry());
        org.junit.jupiter.api.Assertions.assertEquals(first.getCountry(), second.getCountry());
    }

    @Test
    void resolve_invalidHost_shouldReturnUnknown() {
        TestIo.input("clientIp", "not-a-host.invalid");

        GeoIpResult result = GeoIpResolver.resolve("not-a-host.invalid");

        TestIo.output("country", result.getCountry());
        assertUnknown(result);
    }

    @Test
    void resolve_linkLocal_shouldReturnUnknown() {
        TestIo.input("clientIp", "fe80::1");

        GeoIpResult result = GeoIpResolver.resolve("fe80::1");

        TestIo.output("country", result.getCountry());
        assertUnknown(result);
    }

    @Test
    void resolve_privateIp_shouldReturnUnknown() {
        TestIo.input("clientIp", "10.0.0.1");

        GeoIpResult result = GeoIpResolver.resolve("10.0.0.1");

        TestIo.output("country", result.getCountry());
        assertUnknown(result);
    }

    @Test
    void resolve_loopback_shouldReturnUnknown() {
        TestIo.input("clientIp", "127.0.0.1");

        GeoIpResult result = GeoIpResolver.resolve("127.0.0.1");

        TestIo.output("country", result.getCountry());
        assertUnknown(result);
    }

    @Test
    void resolve_null_shouldReturnUnknown() {
        TestIo.input("clientIp", "null");

        GeoIpResult result = GeoIpResolver.resolve(null);

        TestIo.output("country", result.getCountry());
        assertUnknown(result);
    }

    @Test
    void resolve_blank_shouldReturnUnknown() {
        TestIo.input("clientIp", "blank");

        GeoIpResult result = GeoIpResolver.resolve("   ");

        TestIo.output("country", result.getCountry());
        assertUnknown(result);
    }

    @Test
    void resolve_ipv6_shouldNotThrow() {
        TestIo.input("clientIp", "2001:4860:4860::8888");

        GeoIpResult result = GeoIpResolver.resolve("2001:4860:4860::8888");

        TestIo.output("country", result.getCountry());
        org.junit.jupiter.api.Assertions.assertNotNull(result);
    }

    private static void assertChina(String country) {
        org.junit.jupiter.api.Assertions.assertTrue(
                country.contains("中国") || country.startsWith("中国") || "CN".equalsIgnoreCase(country),
                "国家应为中国，实际: " + country);
    }

    private static void assertUnknown(GeoIpResult result) {
        org.junit.jupiter.api.Assertions.assertNull(result.getCountry());
        org.junit.jupiter.api.Assertions.assertNull(result.getProvince());
        org.junit.jupiter.api.Assertions.assertNull(result.getCity());
    }
}
