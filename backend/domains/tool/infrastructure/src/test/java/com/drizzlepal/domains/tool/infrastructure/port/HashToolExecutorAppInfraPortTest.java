package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 摘要哈希执行器测试。 */
class HashToolExecutorAppInfraPortTest {

    private final HashToolExecutorAppInfraPort executor = new HashToolExecutorAppInfraPort();

    @Test
    void defaultSha256() {
        Map<String, Object> params = java.util.Map.of("action", "hash", "text", "hello");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("result"));
        TestIo.output("algorithm", result.get("algorithm"));
        Assertions.assertEquals("SHA-256", result.get("algorithm"));
        Assertions.assertEquals("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824", result.get("result"));
    }

    @Test
    void md5Algorithm() {
        Map<String, Object> params = java.util.Map.of("action", "hash", "text", "hello", "algorithm", "MD5");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("result"));
        Assertions.assertEquals("5d41402abc4b2a76b9719d911017c592", result.get("result"));
    }

    @Test
    void unsupportedAlgorithm_throws() {
        Map<String, Object> params = java.util.Map.of("action", "hash", "text", "hello", "algorithm", "NoSuch");
        TestIo.input("algorithm", "NoSuch");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("不支持的摘要算法"));
    }

    @Test
    void missingText_throws() {
        Map<String, Object> params = java.util.Map.of("action", "hash");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("文本不能为空"));
    }
}
