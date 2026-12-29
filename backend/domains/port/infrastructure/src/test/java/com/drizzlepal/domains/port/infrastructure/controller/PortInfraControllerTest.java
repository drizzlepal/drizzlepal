package com.drizzlepal.domains.port.infrastructure.controller;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.application.service.PortAppService;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** 端口管理 REST 控制器单测（PortAppService 全 Mock，通过反射注入）。 */
class PortInfraControllerTest {

    private PortAppService portService;
    private PortInfraController controller;

    @BeforeEach
    void setUp() throws Exception {
        portService = mock(PortAppService.class);
        controller = new PortInfraController();
        Field field = PortInfraController.class.getDeclaredField("portService");
        field.setAccessible(true);
        field.set(controller, portService);
    }

    private PortDomainAggregate port() {
        return new PortDomainAggregate(PortIdDomainValueObj.of("port-1"), "端口名", "PORT-1", PortTypeDomainEnum.INTERNAL,
                PortCategoryDomainEnum.CRYPTO, "{}", true);
    }

    @Test
    void createPort_shouldReturnCreated() {
        PortDomainAggregate input = port();
        when(portService.createPort(any(PortDomainAggregate.class))).thenReturn(input);

        TestIo.input("action", "createPort");
        PortDomainAggregate result = controller.createPort(input).getBody();

        assertEquals("port-1", result.getId().getValue());
        TestIo.output("created", true);
    }

    @Test
    void getPortById_shouldReturnFound() {
        PortDomainAggregate input = port();
        when(portService.getPortById(anyString())).thenReturn(input);

        TestIo.input("id", "port-1");
        PortDomainAggregate result = controller.getPortById("port-1").getBody();

        assertEquals("port-1", result.getId().getValue());
        TestIo.output("found", true);
    }

    @Test
    void pagePorts_shouldReturnPageResult() {
        PageResult<PortDomainAggregate> page = new PageResult<>(List.of(port()), 1L, 1, 20);
        when(portService.pagePorts(any(Pageable.class), anyString(), anyString(), anyString(), anyBoolean()))
                .thenReturn(page);

        TestIo.input("page", 1);
        PageResult<PortDomainAggregate> result = controller.pagePorts(1, 20, "", "", "", false).getBody();

        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getRecords().size());
        TestIo.output("paged", true);
    }

    @Test
    void updatePort_shouldSetIdAndReturnUpdated() {
        PortDomainAggregate input = port();
        when(portService.updatePort(any(PortDomainAggregate.class))).thenReturn(input);

        TestIo.input("id", "port-1");
        PortDomainAggregate result = controller.updatePort("port-1", input).getBody();

        assertEquals("port-1", result.getId().getValue());
        TestIo.output("updated", true);
    }

    @Test
    void deletePort_shouldReturnNoContent() {
        TestIo.input("id", "port-1");
        controller.deletePort("port-1");

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> controller.deletePort("port-1"));
        TestIo.output("deleted", true);
    }

    @Test
    void invokePort_shouldReturnMap() {
        Map<String, Object> input = new HashMap<>();
        input.put("key", "value");
        Map<String, Object> output = new HashMap<>();
        output.put("result", "ok");
        when(portService.invokePort(anyString(), anyMap())).thenReturn(output);

        TestIo.input("id", "port-1");
        Map<String, Object> result = controller.invokePort("port-1", input).getBody();

        assertEquals("ok", result.get("result"));
        TestIo.output("invoked", true);
    }

    @Test
    void getPortsByCategory_shouldReturnList() {
        when(portService.getPortsByCategory(anyString())).thenReturn(List.of(port()));

        TestIo.input("category", "CRYPTO");
        List<PortDomainAggregate> result = controller.getPortsByCategory("CRYPTO").getBody();

        assertEquals(1, result.size());
        TestIo.output("categoryListed", true);
    }

}
