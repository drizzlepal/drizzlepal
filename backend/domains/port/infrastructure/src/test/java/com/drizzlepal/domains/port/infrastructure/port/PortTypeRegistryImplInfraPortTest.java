package com.drizzlepal.domains.port.infrastructure.port;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.port.PortDomainPort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** {@link PortTypeRegistryImplInfraPort} 单元测试：端口注册表查找与分类。 */
class PortTypeRegistryImplInfraPortTest {

    @Test
    void registerAndFindByCode_shouldWork() {
        PortTypeRegistryImplInfraPort registry = new PortTypeRegistryImplInfraPort();
        ApplicationContext context = mock(ApplicationContext.class);
        PortDomainPort mockPort = mock(PortDomainPort.class);
        when(mockPort.getCode()).thenReturn("crypto.aes");
        when(mockPort.getCategory()).thenReturn(PortCategoryDomainEnum.CRYPTO);

        @SuppressWarnings("unchecked")
        Map<String, PortDomainPort> beans = Map.of("aesInfraPort", mockPort);
        when(context.getBeansOfType(PortDomainPort.class)).thenReturn(beans);

        // Use reflection to set applicationContext since it's @Autowired
        try {
            java.lang.reflect.Field field = PortTypeRegistryImplInfraPort.class.getDeclaredField("applicationContext");
            field.setAccessible(true);
            field.set(registry, context);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        TestIo.input("code", "crypto.aes");
        registry.registerPorts();
        Optional<PortDomainPort> found = registry.findByCode("crypto.aes");
        TestIo.output("found", found.isPresent());

        assertTrue(found.isPresent());
        assertEquals("crypto.aes", found.get().getCode());
    }

    @Test
    void findByCode_notFound_shouldReturnEmpty() {
        PortTypeRegistryImplInfraPort registry = new PortTypeRegistryImplInfraPort();
        ApplicationContext context = mock(ApplicationContext.class);
        when(context.getBeansOfType(PortDomainPort.class)).thenReturn(Map.of());

        try {
            java.lang.reflect.Field field = PortTypeRegistryImplInfraPort.class.getDeclaredField("applicationContext");
            field.setAccessible(true);
            field.set(registry, context);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        TestIo.input("code", "nonexistent");
        registry.registerPorts();
        Optional<PortDomainPort> found = registry.findByCode("nonexistent");
        TestIo.output("found", found.isPresent());

        assertFalse(found.isPresent());
    }

    @Test
    void getByCategory_shouldReturnList() {
        PortTypeRegistryImplInfraPort registry = new PortTypeRegistryImplInfraPort();
        ApplicationContext context = mock(ApplicationContext.class);
        PortDomainPort mockPort = mock(PortDomainPort.class);
        when(mockPort.getCode()).thenReturn("crypto.aes");
        when(mockPort.getCategory()).thenReturn(PortCategoryDomainEnum.CRYPTO);

        @SuppressWarnings("unchecked")
        Map<String, PortDomainPort> beans = Map.of("aesInfraPort", mockPort);
        when(context.getBeansOfType(PortDomainPort.class)).thenReturn(beans);

        try {
            java.lang.reflect.Field field = PortTypeRegistryImplInfraPort.class.getDeclaredField("applicationContext");
            field.setAccessible(true);
            field.set(registry, context);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        TestIo.input("category", "CRYPTO");
        registry.registerPorts();
        List<PortDomainPort> ports = registry.getByCategory(PortCategoryDomainEnum.CRYPTO);
        TestIo.output("size", ports.size());

        assertEquals(1, ports.size());
    }

    @Test
    void getByCategory_unknown_shouldReturnEmpty() {
        PortTypeRegistryImplInfraPort registry = new PortTypeRegistryImplInfraPort();
        ApplicationContext context = mock(ApplicationContext.class);
        when(context.getBeansOfType(PortDomainPort.class)).thenReturn(Map.of());

        try {
            java.lang.reflect.Field field = PortTypeRegistryImplInfraPort.class.getDeclaredField("applicationContext");
            field.setAccessible(true);
            field.set(registry, context);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        TestIo.input("category", "HTTP");
        registry.registerPorts();
        List<PortDomainPort> ports = registry.getByCategory(PortCategoryDomainEnum.HTTP);
        TestIo.output("size", ports.size());

        assertTrue(ports.isEmpty());
    }

    @Test
    void getAll_shouldReturnAllRegistered() {
        PortTypeRegistryImplInfraPort registry = new PortTypeRegistryImplInfraPort();
        ApplicationContext context = mock(ApplicationContext.class);
        PortDomainPort mockPort = mock(PortDomainPort.class);
        when(mockPort.getCode()).thenReturn("crypto.aes");
        when(mockPort.getCategory()).thenReturn(PortCategoryDomainEnum.CRYPTO);

        @SuppressWarnings("unchecked")
        Map<String, PortDomainPort> beans = Map.of("aesInfraPort", mockPort);
        when(context.getBeansOfType(PortDomainPort.class)).thenReturn(beans);

        try {
            java.lang.reflect.Field field = PortTypeRegistryImplInfraPort.class.getDeclaredField("applicationContext");
            field.setAccessible(true);
            field.set(registry, context);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        TestIo.input("getAll", "all ports");
        registry.registerPorts();
        List<PortDomainPort> all = registry.getAll();
        TestIo.output("size", all.size());

        assertEquals(1, all.size());
    }

    @Test
    void contains_shouldWork() {
        PortTypeRegistryImplInfraPort registry = new PortTypeRegistryImplInfraPort();
        ApplicationContext context = mock(ApplicationContext.class);
        PortDomainPort mockPort = mock(PortDomainPort.class);
        when(mockPort.getCode()).thenReturn("crypto.aes");
        when(mockPort.getCategory()).thenReturn(PortCategoryDomainEnum.CRYPTO);

        @SuppressWarnings("unchecked")
        Map<String, PortDomainPort> beans = Map.of("aesInfraPort", mockPort);
        when(context.getBeansOfType(PortDomainPort.class)).thenReturn(beans);

        try {
            java.lang.reflect.Field field = PortTypeRegistryImplInfraPort.class.getDeclaredField("applicationContext");
            field.setAccessible(true);
            field.set(registry, context);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        TestIo.input("code", "crypto.aes");
        registry.registerPorts();
        TestIo.output("contains", registry.contains("crypto.aes"));

        assertTrue(registry.contains("crypto.aes"));
        assertFalse(registry.contains("nonexistent"));
    }

    @Test
    void getByCode_alias_shouldMatchFindByCode() {
        PortTypeRegistryImplInfraPort registry = new PortTypeRegistryImplInfraPort();
        ApplicationContext context = mock(ApplicationContext.class);
        PortDomainPort mockPort = mock(PortDomainPort.class);
        when(mockPort.getCode()).thenReturn("crypto.aes");
        when(mockPort.getCategory()).thenReturn(PortCategoryDomainEnum.CRYPTO);

        @SuppressWarnings("unchecked")
        Map<String, PortDomainPort> beans = Map.of("aesInfraPort", mockPort);
        when(context.getBeansOfType(PortDomainPort.class)).thenReturn(beans);

        try {
            java.lang.reflect.Field field = PortTypeRegistryImplInfraPort.class.getDeclaredField("applicationContext");
            field.setAccessible(true);
            field.set(registry, context);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        TestIo.input("code", "crypto.aes");
        registry.registerPorts();
        Optional<PortDomainPort> byCode = registry.getByCode("crypto.aes");
        Optional<PortDomainPort> findByCode = registry.findByCode("crypto.aes");
        TestIo.output("aliasMatch", byCode.equals(findByCode));

        assertTrue(byCode.isPresent());
        assertEquals(findByCode, byCode);
    }
}
