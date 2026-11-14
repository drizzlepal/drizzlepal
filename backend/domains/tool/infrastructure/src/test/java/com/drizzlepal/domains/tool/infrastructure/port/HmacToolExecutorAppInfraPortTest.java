package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** HMAC 消息认证码执行器测试。 */
class HmacToolExecutorAppInfraPortTest {

    private final HmacToolExecutorAppInfraPort executor = new HmacToolExecutorAppInfraPort();

    @Test
    void defaultHmacSha256() {
        Map<String, Object> params = java.util.Map.of("action", "hmac", "text", "hello", "key", "key");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("result"));
        TestIo.output("algorithm", result.get("algorithm"));
        Assertions.assertEquals("HmacSHA256", result.get("algorithm"));
        Assertions.assertNotNull(result.get("result"));
    }

    @Test
    void hmacMd5_algorithmNormalized() {
        Map<String, Object> params = java.util.Map.of("action", "hmac", "text", "hello", "key", "key",
                "algorithm", "hmacMD5");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("algorithm", result.get("algorithm"));
        Assertions.assertEquals("HmacMD5", result.get("algorithm"));
    }

    @Test
    void unsupportedAlgorithm_throws() {
        Map<String, Object> params = java.util.Map.of("action", "hmac", "text", "hello", "key", "key",
                "algorithm", "NoSuch");
        TestIo.input("algorithm", "NoSuch");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("HMAC 计算失败"));
    }

    @Test
    void missingText_throws() {
        Map<String, Object> params = java.util.Map.of("action", "hmac", "key", "key");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("文本不能为空"));
    }
}
