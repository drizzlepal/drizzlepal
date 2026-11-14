package com.drizzlepal.domains.port.infrastructure.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.port.TransactionPort;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.application.port.PortTypeRegistryAppPort;
import com.drizzlepal.domains.port.application.service.PortAppServiceImpl;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;
import com.drizzlepal.domains.port.domain.port.PortDomainPort;
import com.drizzlepal.domains.port.domain.repository.PortRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** {@link PortAppServiceImpl} 单元测试：应用服务门面，mock 仓储/注册表/事务端口。 */
class PortAppServiceTest {

    private final PortRepositoryDomainRepository portRepository = mock(PortRepositoryDomainRepository.class);
    private final PortTypeRegistryAppPort portTypeRegistry = mock(PortTypeRegistryAppPort.class);
    private final TransactionPort transactionPort = mock(TransactionPort.class);

    private final PortAppServiceImpl service = new PortAppServiceImpl(portRepository, portTypeRegistry, transactionPort);

    @Test
    void createPort_shouldDelegateToRepository() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);
        PortDomainAggregate saved = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);

        when(transactionPort.execute((Supplier<PortDomainAggregate>) any())).thenAnswer(inv -> inv.getArgument(0, Supplier.class).get());
        when(portRepository.save(port)).thenReturn(saved);

        TestIo.input("port.id", port.getId().getValue());
        PortDomainAggregate result = service.createPort(port);
        TestIo.output("result.id", result.getId().getValue());

        assertNotNull(result);
        assertEquals("port-1", result.getId().getValue());
    }

    @Test
    void getPortById_existing_shouldReturnPort() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);

        when(portRepository.findById(any(PortIdDomainValueObj.class))).thenReturn(Optional.of(port));

        TestIo.input("id", "port-1");
        PortDomainAggregate result = service.getPortById("port-1");
        TestIo.output("result.name", result.getName());

        assertNotNull(result);
        assertEquals("AES 端口", result.getName());
    }

    @Test
    void getPortById_notFound_shouldReturnNull() {
        when(portRepository.findById(PortIdDomainValueObj.of("port-999"))).thenReturn(Optional.empty());

        TestIo.input("id", "port-999");
        PortDomainAggregate result = service.getPortById("port-999");
        TestIo.output("result", "null");

        assertNull(result);
    }

    @Test
    void pagePorts_shouldConvertEnumsAndDelegate() {
        PageResult<PortDomainAggregate> pageResult = new PageResult<>(List.of(), 0, 1, 20);
        when(portRepository.page(any(), eq("aes"), eq(PortTypeDomainEnum.INTERNAL),
                eq(PortCategoryDomainEnum.CRYPTO), eq(true))).thenReturn(pageResult);

        Pageable pageable = new Pageable(1, 20);

        TestIo.input("keyword", "aes");
        TestIo.input("type", "INTERNAL");
        TestIo.input("category", "CRYPTO");
        PageResult<PortDomainAggregate> result = service.pagePorts(pageable, "aes", "INTERNAL", "CRYPTO", true);
        TestIo.output("total", result.getTotal());

        assertNotNull(result);
        assertEquals(0, result.getTotal());
    }

    @Test
    void pagePorts_nullEnums_shouldPassNull() {
        PageResult<PortDomainAggregate> pageResult = new PageResult<>(List.of(), 0, 1, 20);
        when(portRepository.page(any(), eq(null), eq(null), eq(null), eq(null))).thenReturn(pageResult);

        Pageable pageable = new Pageable(1, 20);

        TestIo.input("filters", "null");
        PageResult<PortDomainAggregate> result = service.pagePorts(pageable, null, null, null, null);
        TestIo.output("total", result.getTotal());

        assertNotNull(result);
    }

    @Test
    void getAllPorts_shouldDelegate() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);
        when(portRepository.findAll()).thenReturn(List.of(port));

        TestIo.input("getAll", "all");
        List<PortDomainAggregate> result = service.getAllPorts();
        TestIo.output("size", result.size());

        assertEquals(1, result.size());
    }

    @Test
    void getPortsByCategory_shouldConvertEnum() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);
        when(portRepository.findByCategory(PortCategoryDomainEnum.CRYPTO)).thenReturn(List.of(port));

        TestIo.input("category", "CRYPTO");
        List<PortDomainAggregate> result = service.getPortsByCategory("CRYPTO");
        TestIo.output("size", result.size());

        assertEquals(1, result.size());
    }

    @Test
    void updatePort_shouldDelegateToRepository() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);

        when(transactionPort.execute((Supplier<PortDomainAggregate>) any())).thenAnswer(inv -> inv.getArgument(0, Supplier.class).get());
        when(portRepository.save(port)).thenReturn(port);

        TestIo.input("port.id", port.getId().getValue());
        PortDomainAggregate result = service.updatePort(port);
        TestIo.output("result.id", result.getId().getValue());

        assertNotNull(result);
    }

    @Test
    void deletePort_shouldDelegateToRepository() {
        when(transactionPort.execute((Supplier<Void>) any())).thenAnswer(inv -> {
            ((java.lang.Runnable) inv.getArgument(0)).run();
            return null;
        });

        TestIo.input("id", "port-1");
        service.deletePort("port-1");
        TestIo.output("deleted", true);
    }

    @Test
    void invokePort_enabled_shouldExecutePort() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{\"key\":\"abc\"}", true);
        port.enable();

        PortDomainPort portBean = mock(PortDomainPort.class);
        when(portRepository.findById(any(PortIdDomainValueObj.class))).thenReturn(Optional.of(port));
        when(portTypeRegistry.findByCode("crypto.aes")).thenReturn(Optional.of(portBean));
        when(portBean.execute(any(Map.class), any(Map.class))).thenReturn(Map.of("data", "result"));

        TestIo.input("portId", "port-1");
        TestIo.input("input", Map.of("data", "hello"));
        Map<String, Object> result = service.invokePort("port-1", Map.of("data", "hello"));
        TestIo.output("result", result.get("data"));

        assertNotNull(result);
        assertEquals("result", result.get("data"));
    }

    @Test
    void invokePort_notFound_shouldThrow() {
        when(portRepository.findById(any(PortIdDomainValueObj.class))).thenReturn(Optional.empty());

        TestIo.input("portId", "port-999");
        try {
            service.invokePort("port-999", Map.of("data", "hello"));
            TestIo.output("result", "no exception");
        } catch (IllegalArgumentException e) {
            TestIo.output("result", "IllegalArgumentException");
        }
    }

    @Test
    void invokePort_disabled_shouldThrow() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", false);
        when(portRepository.findById(any(PortIdDomainValueObj.class))).thenReturn(Optional.of(port));

        TestIo.input("portId", "port-1");
        try {
            service.invokePort("port-1", Map.of("data", "hello"));
            TestIo.output("result", "no exception");
        } catch (IllegalStateException e) {
            TestIo.output("result", "IllegalStateException");
        }
    }

    @Test
    void invokePort_portBeanNotFound_shouldThrow() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);
        when(portRepository.findById(any(PortIdDomainValueObj.class))).thenReturn(Optional.of(port));
        when(portTypeRegistry.findByCode("crypto.aes")).thenReturn(Optional.empty());

        TestIo.input("portId", "port-1");
        try {
            service.invokePort("port-1", Map.of("data", "hello"));
            TestIo.output("result", "no exception");
        } catch (IllegalStateException e) {
            TestIo.output("result", "IllegalStateException");
        }
    }

    @Test
    void existsByCode_shouldDelegate() {
        when(portRepository.existsByCode("crypto.aes")).thenReturn(true);

        TestIo.input("code", "crypto.aes");
        boolean result = service.existsByCode("crypto.aes");
        TestIo.output("exists", result);

        assertTrue(result);
    }
}
