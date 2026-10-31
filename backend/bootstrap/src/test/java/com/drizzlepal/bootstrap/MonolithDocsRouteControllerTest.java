package com.drizzlepal.bootstrap;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.commons.web.exception.GlobalExceptionHandler;

class MonolithDocsRouteControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new MonolithDocsRouteController(
                        List.of(GroupedOpenApi.builder().group("auth").packagesToScan("com.drizzlepal").build())))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void redirectToUiWithPrimaryGroup() throws Exception {
        TestIo.input("group", "auth");
        MvcResult result = mockMvc.perform(get("/drizzlepal/apidoc/auth/swagger"))
                .andExpect(status().is3xxRedirection()).andReturn();
        TestIo.output("status", result.getResponse().getStatus());
        TestIo.output("redirectedUrl", result.getResponse().getRedirectedUrl());
        assertTrue(result.getResponse().getRedirectedUrl().contains("urls.primaryName=auth"));
    }

    @Test
    void forwardGroupJson() throws Exception {
        TestIo.input("group", "auth");
        MvcResult result = mockMvc.perform(get("/drizzlepal/apidoc/auth/json")).andExpect(status().isOk())
                .andExpect(forwardedUrl("/v3/api-docs/auth")).andReturn();
        TestIo.output("status", result.getResponse().getStatus());
    }

    @Test
    void unknownGroupNotFound() throws Exception {
        TestIo.input("group", "unknown");
        MvcResult result = mockMvc.perform(get("/drizzlepal/apidoc/unknown/json")).andExpect(status().isNotFound())
                .andReturn();
        TestIo.output("status", result.getResponse().getStatus());
        TestIo.output("body", result.getResponse().getContentAsString());
    }

}
