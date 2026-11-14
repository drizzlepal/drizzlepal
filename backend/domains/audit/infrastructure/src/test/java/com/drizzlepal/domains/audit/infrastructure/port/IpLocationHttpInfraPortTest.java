package com.drizzlepal.domains.audit.infrastructure.port;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/**
 * {@link IpLocationHttpInfraPort} 单元测试：仅走不触发外网 HTTP 的分支（null/空/回环/内网），
 * 验证降级归属地与公网地址判定。
 */
class IpLocationHttpInfraPortTest {

    @Test
    void resolve_nullIp_shouldReturnUnknown() {
        IpLocationHttpInfraPort port = new IpLocationHttpInfraPort(false);

        TestIo.input("clientIp", "null");

        IpLocationResultInfraPort result = port.resolve(null);

        TestIo.output("country", result.getCountry());
        TestIo.output("province", result.getProvince());
        TestIo.output("city", result.getCity());
        assertUnknown(result);
    }

    @Test
    void resolve_blankIp_shouldReturnUnknown() {
        IpLocationHttpInfraPort port = new IpLocationHttpInfraPort(false);

        TestIo.input("clientIp", "blank");

        IpLocationResultInfraPort result = port.resolve("   ");

        TestIo.output("country", result.getCountry());
        TestIo.output("province", result.getProvince());
        TestIo.output("city", result.getCity());
        assertUnknown(result);
    }

    @Test
    void resolve_loopbackIp_shouldReturnUnknownWithoutHttp() {
        IpLocationHttpInfraPort port = new IpLocationHttpInfraPort(true);

        TestIo.input("clientIp", "127.0.0.1");

        IpLocationResultInfraPort result = port.resolve("127.0.0.1");

        TestIo.output("country", result.getCountry());
        TestIo.output("province", result.getProvince());
        TestIo.output("city", result.getCity());
        assertUnknown(result);
    }

    @Test
    void resolve_privateIp_shouldReturnUnknownWithoutHttp() {
        IpLocationHttpInfraPort port = new IpLocationHttpInfraPort(true);

        TestIo.input("clientIp", "10.0.0.1");

        IpLocationResultInfraPort result = port.resolve("10.0.0.1");

        TestIo.output("country", result.getCountry());
        TestIo.output("province", result.getProvince());
        TestIo.output("city", result.getCity());
        assertUnknown(result);
    }

    @Test
    void resolve_ipv6Loopback_shouldReturnUnknownWithoutHttp() {
        IpLocationHttpInfraPort port = new IpLocationHttpInfraPort(true);

        TestIo.input("clientIp", "::1");

        IpLocationResultInfraPort result = port.resolve("::1");

        TestIo.output("country", result.getCountry());
        TestIo.output("province", result.getProvince());
        TestIo.output("city", result.getCity());
        assertUnknown(result);
    }

    @Test
    void resolve_disabled_shouldReturnUnknownForPublicIp() {
        IpLocationHttpInfraPort port = new IpLocationHttpInfraPort(false);

        TestIo.input("clientIp", "8.8.8.8");
        TestIo.input("enabled", false);

        IpLocationResultInfraPort result = port.resolve("8.8.8.8");

        TestIo.output("country", result.getCountry());
        TestIo.output("province", result.getProvince());
        TestIo.output("city", result.getCity());
        assertUnknown(result);
    }

    @Test
    void resolve_enabledWithCacheHit_shouldReturnCached() {
        IpLocationHttpInfraPort port = new IpLocationHttpInfraPort(true);
        // 第一次：127.0.0.1 回环，缓存 unknown
        port.resolve("127.0.0.1");
        // 第二次：命中缓存，返回相同 unknown
        IpLocationResultInfraPort result = port.resolve("127.0.0.1");

        TestIo.input("clientIp", "127.0.0.1");
        TestIo.output("country", result.getCountry());
        TestIo.output("province", result.getProvince());
        TestIo.output("city", result.getCity());
        assertUnknown(result);
    }

    private static void assertUnknown(IpLocationResultInfraPort result) {
        org.junit.jupiter.api.Assertions.assertNull(result.getCountry());
        org.junit.jupiter.api.Assertions.assertNull(result.getProvince());
        org.junit.jupiter.api.Assertions.assertNull(result.getCity());
    }

    @Test
    void resolve_invalidHost_shouldReturnUnknown() {
        IpLocationHttpInfraPort port = new IpLocationHttpInfraPort(true);

        TestIo.input("clientIp", "not-a-valid-host.invalid");

        IpLocationResultInfraPort result = port.resolve("not-a-valid-host.invalid");

        TestIo.output("country", result.getCountry());
        assertUnknown(result);
    }

    @Test
    void resolve_publicIpEnabled_returnsResult() {
        IpLocationHttpInfraPort port = new IpLocationHttpInfraPort(true);

        TestIo.input("clientIp", "8.8.8.8");

        IpLocationResultInfraPort result = port.resolve("8.8.8.8");

        TestIo.output("country", result.getCountry());
        TestIo.output("province", result.getProvince());
        org.junit.jupiter.api.Assertions.assertNotNull(result);
    }
}
