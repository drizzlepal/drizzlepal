package com.drizzlepal.domains.risk.infrastructure.controller;

import java.util.Optional;

import jakarta.servlet.ServletException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.domain.repository.RiskBlacklistRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskWhitelistRepositoryDomainRepository;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RiskListInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class RiskListControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RiskBlacklistRepositoryDomainRepository blacklistRepository;

    @MockitoBean
    private RiskWhitelistRepositoryDomainRepository whitelistRepository;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void addBlacklist_shouldReturn200() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(blacklistRepository.exists("IP", "1.2.3.4")).thenReturn(false);

        TestIo.input("type", "IP");
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/admin/risk/lists/blacklist").param("type", "IP").param("value", "1.2.3.4")
                .param("reason", "恶意IP")).andExpect(status().isOk());
        org.mockito.Mockito.verify(blacklistRepository).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deleteBlacklist_shouldReturn200() throws Exception {
        TestIo.input("id", "bl-1");
        TestIo.output("status", 200);
        mockMvc.perform(delete("/api/admin/risk/lists/blacklist/bl-1")).andExpect(status().isOk());
        verify(blacklistRepository).delete("bl-1");
    }

    @Test
    void addWhitelist_exists_shouldNotSave() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(whitelistRepository.exists("UID", "user-1")).thenReturn(true);

        TestIo.input("type", "UID");
        // @WebMvcTest 上下文未装配 GlobalExceptionHandler：重复白名单抛出的 IllegalArgumentException
        // 由 MockMvc 直接上抛（或被解析为错误状态）。本用例只验证：重复时不落库。
        try {
            mockMvc.perform(post("/api/admin/risk/lists/whitelist").param("type", "UID").param("value", "user-1")
                    .param("reason", "白名单重复"));
            TestIo.output("outcome", "request-resolved");
        } catch (IllegalStateException | ServletException e) {
            TestIo.output("outcome", e.getClass().getSimpleName());
        }
        verify(whitelistRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

}
