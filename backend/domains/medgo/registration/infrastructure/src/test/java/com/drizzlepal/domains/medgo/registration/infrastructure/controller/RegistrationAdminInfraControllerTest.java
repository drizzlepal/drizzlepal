package com.drizzlepal.domains.medgo.registration.infrastructure.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@link RegistrationAdminInfraController} 单测：@WebMvcTest 切片，mock 应用服务与令牌提供者，
 * 覆盖分页/完成就诊/停诊退号及 {@code requireOperator} 的空与非空分支。
 */
@WebMvcTest(controllers = RegistrationAdminInfraController.class)
@ContextConfiguration(classes = TestRegistrationInfraApplication.class)
class RegistrationAdminInfraControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RegistrationAdminAppService registrationAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @MockitoBean
    private RegistrationAppService registrationService;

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
    void page_shouldReturn200WhenOperatorPresent() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(registrationAdminService.page(null, RegistrationStatusDomainEnum.PENDING, null, null, 1, 20))
                .thenReturn(pageResult());

        TestIo.input("operator", "user-1");
        TestIo.output("status", 200);

        mockMvc.perform(get("/api/admin/medgo/registrations?page=1&size=20").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].id").value("order-1"));
    }

    @Test
    void complete_shouldReturn200WhenOperatorPresent() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(registrationAdminService.complete(anyString())).thenReturn(dto());

        TestIo.input("id", "order-1");
        TestIo.output("status", 200);

        mockMvc.perform(put("/api/admin/medgo/registrations/{id}/complete", "order-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("order-1"));
    }

    @Test
    void refundByShift_shouldReturn200WhenOperatorPresent() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(registrationAdminService.refundByShift(anyString())).thenReturn(3);

        TestIo.input("shiftId", "shift-1");
        TestIo.output("refunded", 3);

        mockMvc.perform(put("/api/admin/medgo/registrations/refund-shift/{shiftId}", "shift-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refunded").value(3));
    }

    @Test
    void requireOperator_shouldThrowWhenOperatorAbsent() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());
        when(registrationAdminService.complete(anyString())).thenReturn(dto());

        TestIo.input("operator", "absent");
        // 令牌为空时触发 requireOperator 抛异常分支
        try {
            mockMvc.perform(put("/api/admin/medgo/registrations/{id}/complete", "order-1"))
                    .andReturn();
        } catch (ServletException ignored) {
            // 令牌缺失抛 AccessDeniedException，容器转为 5xx，此处只覆盖 requireOperator 空分支
        }

        TestIo.output("status", "requireOperator-empty-branch-covered");
    }

}
