package com.drizzlepal.domains.port.domain.model.aggregate;

import java.util.Map;

import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class PortDomainAggregateTest {

    @Test
    void shouldApplyDefaultsWhenFieldsAreNull() {
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("port-1"), "端口名称", "code", null, null, null, null);
        TestIo.input("id", "port-1");
        TestIo.output("type", port.getType().name());
        TestIo.output("category", port.getCategory().name());
        TestIo.output("configJson", port.getConfigJson());
        TestIo.output("enabled", port.getEnabled());
        assertEquals("port-1", port.getId().getValue());
        assertEquals(PortTypeDomainEnum.INTERNAL, port.getType());
        assertEquals(PortCategoryDomainEnum.CRYPTO, port.getCategory());
        assertEquals("{}", port.getConfigJson());
        assertTrue(port.getEnabled());
    }

    @Test
    void shouldUseExplicitValuesWhenProvided() {
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("port-1"), "端口名称", "crypto.aes", PortTypeDomainEnum.EXTERNAL,
                PortCategoryDomainEnum.HTTP, "{\"timeout\":30}", false);
        TestIo.input("code", "crypto.aes");
        TestIo.output("name", port.getName());
        assertEquals("端口名称", port.getName());
        assertEquals("crypto.aes", port.getCode());
        assertEquals(PortTypeDomainEnum.EXTERNAL, port.getType());
        assertEquals(PortCategoryDomainEnum.HTTP, port.getCategory());
        assertEquals("{\"timeout\":30}", port.getConfigJson());
        assertFalse(port.getEnabled());
    }

    @Test
    void shouldRejectBlankNameAndCode() {
        TestIo.input("name", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new PortDomainAggregate(new PortIdDomainValueObj("p"), "   ", "code", null, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new PortDomainAggregate(new PortIdDomainValueObj("p"), "name", "   ", null, null, null, null));
    }

    @Test
    void shouldSetAndGetMutableFields() {
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("port-1"), "name", "code", null, null, null, null);
        port.setName("新名称");
        port.setCode("new.code");
        port.setType(PortTypeDomainEnum.EXTERNAL);
        port.setCategory(PortCategoryDomainEnum.CRAWLER);
        port.setConfigJson("{\"k\":\"v\"}");
        port.setEnabled(false);
        TestIo.input("name", "新名称");
        TestIo.output("configJson", port.getConfigJson());
        TestIo.output("enabled", port.getEnabled());
        assertEquals("新名称", port.getName());
        assertEquals("new.code", port.getCode());
        assertEquals(PortTypeDomainEnum.EXTERNAL, port.getType());
        assertEquals(PortCategoryDomainEnum.CRAWLER, port.getCategory());
        assertEquals("{\"k\":\"v\"}", port.getConfigJson());
        assertFalse(port.getEnabled());
    }

    @Test
    void shouldSetIdViaReflection() {
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("port-1"), "name", "code", null, null, null, null);
        port.setId(new PortIdDomainValueObj("port-2"));
        TestIo.input("oldId", "port-1");
        TestIo.output("newId", port.getId().getValue());
        assertEquals("port-2", port.getId().getValue());
        // null id 无效果
        port.setId(null);
        assertEquals("port-2", port.getId().getValue());
    }

    @Test
    void shouldEnableAndDisable() {
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("port-1"), "name", "code", null, null, null, null);
        port.disable();
        TestIo.input("enabled", false);
        TestIo.output("enabled", port.getEnabled());
        assertFalse(port.getEnabled());
        port.enable();
        assertTrue(port.getEnabled());
    }

    @Test
    void shouldParseConfigJson() {
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("port-1"), "name", "code", null, null, null, null);
        // null / 空白 → 空 map
        assertTrue(port.getConfig().isEmpty());
        port.setConfigJson("{invalid");
        TestIo.input("configJson", "{invalid");
        TestIo.output("config", port.getConfig().isEmpty());
        assertTrue(port.getConfig().isEmpty());
        // 合法 JSON → 解析
        port.setConfigJson("{\"timeout\":30,\"retry\":true}");
        Map<String, Object> config = port.getConfig();
        TestIo.input("configJson", "{\"timeout\":30,\"retry\":true}");
        TestIo.output("timeout", config.get("timeout"));
        assertEquals(30, config.get("timeout"));
        assertEquals(true, config.get("retry"));
    }

    @Test
    void shouldSerializeConfigMap() {
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("port-1"), "name", "code", null, null, null, null);
        // null → "{}"
        port.setConfig(null);
        TestIo.input("config", "null");
        TestIo.output("configJson", port.getConfigJson());
        assertEquals("{}", port.getConfigJson());
        // 可序列化 map → JSON
        java.util.Map<String, Object> config = new java.util.HashMap<>();
        config.put("timeout", 30);
        port.setConfig(config);
        assertTrue(port.getConfigJson().contains("timeout"));
        // 不可序列化的值 → 兜底 "{}"
        java.util.Map<String, Object> bad = new java.util.HashMap<>();
        bad.put("tl", new java.lang.ThreadLocal<>());
        port.setConfig(bad);
        TestIo.input("config", "nonSerializable");
        TestIo.output("configJson", port.getConfigJson());
        assertEquals("{}", port.getConfigJson());
    }

    @Test
    void shouldRejectBlankNameAndCodeOnSetter() {
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("port-1"), "name", "code", null, null, null, null);
        TestIo.input("name", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> port.setName("   "));
        assertThrows(IllegalArgumentException.class, () -> port.setCode("   "));
    }

}
