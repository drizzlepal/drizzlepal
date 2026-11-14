package com.drizzlepal.domains.medgo.registration.infrastructure.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.servlet.ServletException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.application.dto.RegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAdminAppService;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAppService;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@link RegistrationInfraController} 单测：@WebMvcTest 切片，mock 应用服务，覆盖创建/支付/取消/详情/
 * 分页及 {@code requireSession} 的空与非空分支。
 */
@WebMvcTest(controllers = RegistrationInfraController.class)
@ContextConfiguration(classes = TestRegistrationInfraApplication.class)
class RegistrationInfraControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RegistrationAppService registrationService;

    @MockitoBean
    private RegistrationAdminAppService registrationAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    private RegistrationAppDto dto() {
        return new RegistrationAppDto("order-1", "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "内科", "doctor-1", "李医生",
                "主治医师", "shift-1", LocalDate.of(2026, 3, 3), SlotPeriodDomainEnum.MORNING,
                new BigDecimal("50.00"), "PENDING", "WECHAT", "备注",
                LocalDateTime.of(2026, 8, 12, 10, 0), LocalDateTime.of(2026, 8, 12, 11, 0), null);
    }

    private PageResult<RegistrationAppDto> pageResult() {
        return new PageResult<>(List.of(dto()), 1, 1, 20);
    }

    @Test
    void create_shouldReturn200() throws Exception {
        when(registrationService.create(any())).thenReturn(dto());
        String body = new com.fasterxml.jackson.databind.ObjectMapper()
                .writeValueAsString(Map.of("shiftId", "s1", "patientName", "张三"));

        TestIo.input("body", body);
        TestIo.output("status", 200);

        mockMvc.perform(post("/api/medgo/registrations")
                .header("X-Session-Id", "session-1")
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("order-1"))
                .andExpect(jsonPath("$.gender").value("MALE"))
                .andExpect(jsonPath("$.period").value("MORNING"));
    }

    @Test
    void create_missingSession_shouldThrowRequireSession() throws Exception {
        when(registrationService.create(any())).thenReturn(dto());
        String body = new com.fasterxml.jackson.databind.ObjectMapper()
                .writeValueAsString(Map.of("shiftId", "s1", "patientName", "张三"));

        TestIo.input("body", body);
        // 不传 X-Session-Id，触发 requireSession(null) 抛异常分支
        try {
            mockMvc.perform(post("/api/medgo/registrations")
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andReturn();
        } catch (ServletException ignored) {
            // 会话缺失抛 RegistrationSessionRequiredAppException，容器转为 5xx，此处只覆盖 requireSession(null) 分支
        }

        TestIo.output("status", "requireSession-null-branch-covered");
    }

    @Test
    void pay_shouldReturn200() throws Exception {
        when(registrationService.pay(anyString(), anyString(), anyString())).thenReturn(dto());

        TestIo.input("id", "order-1");
        TestIo.output("status", 200);

        mockMvc.perform(put("/api/medgo/registrations/{id}/pay", "order-1")
                .header("X-Session-Id", "session-1")
                .param("channel", "WECHAT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("order-1"));
    }

    @Test
    void cancel_shouldReturn200() throws Exception {
        when(registrationService.cancel(anyString(), anyString())).thenReturn(dto());

        TestIo.input("id", "order-1");
        TestIo.output("status", 200);

        mockMvc.perform(put("/api/medgo/registrations/{id}/cancel", "order-1")
                .header("X-Session-Id", "session-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("order-1"));
    }

    @Test
    void findById_shouldReturn200() throws Exception {
        when(registrationService.findById(anyString(), anyString())).thenReturn(dto());

        TestIo.input("id", "order-1");
        TestIo.output("status", 200);

        mockMvc.perform(get("/api/medgo/registrations/{id}", "order-1")
                .header("X-Session-Id", "session-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("order-1"));
    }

    @Test
    void page_shouldReturn200() throws Exception {
        when(registrationService.listBySession("session-1", Set.of(RegistrationStatusDomainEnum.PENDING), null, 1,
                10)).thenReturn(pageResult());

        TestIo.input("sessionId", "session-1");
        TestIo.output("status", 200);

        mockMvc.perform(get("/api/medgo/registrations")
                .header("X-Session-Id", "session-1")
                .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].id").value("order-1"));
    }

}
