package com.drizzlepal.domains.port.infrastructure.controller;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 端口管理控制器单测：分页（含过滤条件）、详情与调用端口。 */
@WebMvcTest(controllers = PortInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class PortControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PortAppService portService;

    @Test
    void page_shouldReturnPagedPorts() throws Exception {
        when(portService.pagePorts(any(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(new PageResult<>(List.of(port("port-1", "AES 端口")), 1, 1, 20));

        TestIo.input("params", "page=1&size=20");
        TestIo.output("total", 1);
        mockMvc.perform(get("/api/ports").param("page", "1").param("size", "20")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records[0].id.value").value("port-1"))
                .andExpect(jsonPath("$.records[0].name").value("AES 端口"))
                .andExpect(jsonPath("$.records[0].type").value("INTERNAL"))
                .andExpect(jsonPath("$.records[0].category").value("CRYPTO"));
    }

    @Test
    void page_shouldPassFiltersAndPageableToService() throws Exception {
        when(portService.pagePorts(any(), eq("aes"), eq("INTERNAL"), eq("CRYPTO"), eq(true)))
                .thenReturn(new PageResult<>(List.of(), 0, 2, 10));

        TestIo.input("params", "page=2&size=10&keyword=aes&type=INTERNAL&category=CRYPTO&enabled=true");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/ports").param("page", "2").param("size", "10").param("keyword", "aes")
                .param("type", "INTERNAL").param("category", "CRYPTO").param("enabled", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.records").isEmpty());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(portService).pagePorts(pageableCaptor.capture(), eq("aes"), eq("INTERNAL"), eq("CRYPTO"), eq(true));
        assertEquals(2, pageableCaptor.getValue().getPage());
        assertEquals(10, pageableCaptor.getValue().getSize());
    }

    @Test
    void getPortById_shouldReturnPort() throws Exception {
        when(portService.getPortById("port-1")).thenReturn(port("port-1", "AES 端口"));

        TestIo.input("portId", "port-1");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/ports/port-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id.value").value("port-1")).andExpect(jsonPath("$.name").value("AES 端口"))
                .andExpect(jsonPath("$.code").value("aes-port"))
                .andExpect(jsonPath("$.configJson").value("{\"key\":\"aeskey\"}"))
                .andExpect(jsonPath("$.enabled").value(true));
    }

    @Test
    void invokePort_shouldReturnResultMap() throws Exception {
        when(portService.invokePort(eq("port-1"), eq(Map.of("data", "hello"))))
                .thenReturn(Map.of("encoded", "aGVsbG8="));
        String body = "{\"data\":\"hello\"}";

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/ports/port-1/invoke").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.encoded").value("aGVsbG8="));
        verify(portService).invokePort(eq("port-1"), eq(Map.of("data", "hello")));
    }

    @Test
    void createPort_shouldReturnCreatedPort() throws Exception {
        PortDomainAggregate newPort = new PortDomainAggregate(PortIdDomainValueObj.of("port-2"), "RSA 端口",
                "crypto.rsa", PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{\"key\":\"rsakey\"}", true);
        when(portService.createPort(any())).thenReturn(newPort);

        String body = "{\"id\":{\"value\":\"port-2\"},\"name\":\"RSA 端口\",\"code\":\"crypto.rsa\",\"type\":\"INTERNAL\",\"category\":\"CRYPTO\",\"configJson\":\"{\\\"key\\\":\\\"rsakey\\\"}\",\"enabled\":true}";

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/ports").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id.value").value("port-2"))
                .andExpect(jsonPath("$.name").value("RSA 端口"));
    }

    @Test
    void updatePort_shouldReturnUpdatedPort() throws Exception {
        PortDomainAggregate updatedPort = new PortDomainAggregate(PortIdDomainValueObj.of("port-1"), "AES 端口 已更新",
                "aes-port", PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{\"key\":\"aeskey\"}", true);
        when(portService.updatePort(any())).thenReturn(updatedPort);

        String body = "{\"id\":{\"value\":\"port-1\"},\"name\":\"AES 端口 已更新\",\"code\":\"aes-port\",\"type\":\"INTERNAL\",\"category\":\"CRYPTO\",\"configJson\":\"{\\\"key\\\":\\\"aeskey\\\"}\",\"enabled\":true}";

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(put("/api/ports/port-1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id.value").value("port-1"))
                .andExpect(jsonPath("$.name").value("AES 端口 已更新"));
    }

    @Test
    void deletePort_shouldReturnNoContent() throws Exception {
        TestIo.input("portId", "port-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/ports/port-1")).andExpect(status().isNoContent());
    }

    @Test
    void getPortsByCategory_shouldReturnList() throws Exception {
        when(portService.getPortsByCategory("CRYPTO"))
                .thenReturn(List.of(port("port-1", "AES 端口"), port("port-2", "RSA 端口")));

        TestIo.input("category", "CRYPTO");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/ports/category/CRYPTO")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id.value").value("port-1"))
                .andExpect(jsonPath("$[1].id.value").value("port-2"));
    }

    /** 构造端口聚合假数据。 */
    private PortDomainAggregate port(String id, String name) {
        return new PortDomainAggregate(PortIdDomainValueObj.of(id), name, "aes-port", PortTypeDomainEnum.INTERNAL,
                PortCategoryDomainEnum.CRYPTO, "{\"key\":\"aeskey\"}", true);
    }

}
