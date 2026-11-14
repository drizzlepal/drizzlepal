package com.drizzlepal.domains.audit.infrastructure.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** 审计参数脱敏摘要工具测试。 */
class AuditParamsDigestInfraConfigTest {

    @Test
    void digest_null_returnsEmpty() {
        TestIo.input("value", "null");
        String result = AuditParamsDigestInfraConfig.digest(null);
        TestIo.output("digest", result);
        Assertions.assertEquals("", result);
    }

    @Test
    void digest_emptyArray_returnsEmpty() {
        TestIo.input("value", "empty-array");
        String result = AuditParamsDigestInfraConfig.digest(new Object[0]);
        TestIo.output("digest", result);
        Assertions.assertEquals("", result);
    }

    @Test
    void digest_emptyMap_returnsEmpty() {
        TestIo.input("value", "empty-map");
        String result = AuditParamsDigestInfraConfig.digest(Map.of());
        TestIo.output("digest", result);
        Assertions.assertEquals("", result);
    }

    @Test
    void digest_sensitiveString_masked() {
        TestIo.input("value", "my-password-123");
        String result = AuditParamsDigestInfraConfig.digest("my-password-123");
        TestIo.output("digest", result);
        Assertions.assertEquals("\"***\"", result);
    }

    @Test
    void digest_plainString_kept() {
        TestIo.input("value", "hello");
        String result = AuditParamsDigestInfraConfig.digest("hello");
        TestIo.output("digest", result);
        Assertions.assertEquals("\"hello\"", result);
    }

    @Test
    void digest_map_masksSensitiveKeys() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("password", "secret");
        params.put("name", "alice");
        TestIo.input("params", params);
        String result = AuditParamsDigestInfraConfig.digest(params);
        TestIo.output("digest", result);
        Assertions.assertTrue(result.contains("\"password\":\"***\""));
        Assertions.assertTrue(result.contains("\"name\":\"alice\""));
    }

    @Test
    void digest_nonStringKey_notSensitive() {
        Map<Object, Object> params = new LinkedHashMap<>();
        params.put(1, "value");
        TestIo.input("params", params);
        String result = AuditParamsDigestInfraConfig.digest(params);
        TestIo.output("digest", result);
        Assertions.assertTrue(result.contains("\"1\""));
        Assertions.assertTrue(result.contains("\"value\""));
    }

    @Test
    void digest_array_masksEach() {
        Object[] args = { "token-abc", "plain" };
        TestIo.input("args", args);
        String result = AuditParamsDigestInfraConfig.digest(args);
        TestIo.output("digest", result);
        Assertions.assertTrue(result.contains("\"0\":\"***\""));
        Assertions.assertTrue(result.contains("\"1\":\"plain\""));
    }

    @Test
    void digest_nestedMapAndArray() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("secret", "x");
        Object[] nested = { inner };
        TestIo.input("value", "nested");
        String result = AuditParamsDigestInfraConfig.digest(nested);
        TestIo.output("digest", result);
        Assertions.assertTrue(result.contains("\"secret\":\"***\""));
    }

    @Test
    void digest_longString_truncated() {
        String longText = "a".repeat(2000);
        TestIo.input("length", longText.length());
        String result = AuditParamsDigestInfraConfig.digest(longText);
        TestIo.output("length", result.length());
        Assertions.assertTrue(result.endsWith("..."));
        Assertions.assertEquals(1027, result.length());
    }

    @Test
    void digest_unserializable_returnsPlaceholder() {
        TestIo.input("value", "self-referencing");
        String result = AuditParamsDigestInfraConfig.digest(new SelfRef());
        TestIo.output("digest", result);
        Assertions.assertEquals("[unserializable-args]", result);
    }

    /** 自引用对象：Jackson 序列化时无限递归，触发序列化异常。 */
    static class SelfRef {

        public SelfRef getSelf() {
            return this;
        }
    }
}
