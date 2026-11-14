package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** IP 归属地执行器测试（参数校验 + 网络异常兜底）。 */
class IpLocationToolExecutorAppInfraPortTest {

    private final IpLocationToolExecutorAppInfraPort executor = new IpLocationToolExecutorAppInfraPort();

    @Test
    void missingIp_throws() {
        Map<String, Object> params = java.util.Map.of("action", "ip-location");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("IP 地址参数"));
    }

    @Test
    void selfOrCurrentIp_throws() {
        Map<String, Object> params = java.util.Map.of("action", "ip-location", "ip", "self");
        TestIo.input("ip", "self");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("IP 地址参数"));
    }

    @Test
    void invalidIp_throws() {
        Map<String, Object> params = java.util.Map.of("action", "ip-location", "ip", "999.999.999.999");
        TestIo.input("ip", "999.999.999.999");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("无效的 IP 地址"));
    }

    @Test
    void validIp_queriesApiOrWrapsFailure() {
        Map<String, Object> params = java.util.Map.of("action", "ip-location", "ip", "192.0.2.1");
        TestIo.input("ip", "192.0.2.1");
        try {
            Map<String, Object> result = executor.execute(params);
            TestIo.output("result", result);
            Assertions.assertEquals("192.0.2.1", result.get("ip"));
        } catch (ToolExecutionExceptionDomainException ex) {
            TestIo.output("message", ex.getMessage());
            Assertions.assertTrue(ex.getMessage().contains("IP 归属地查询失败") || ex.getMessage().contains("IP 查询服务异常"));
        }
    }
}
