package com.drizzlepal.domains.risk.infrastructure.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.test.TestIo;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RiskCaptchaInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class RiskCaptchaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void generate_shouldReturnCaptchaId() throws Exception {
        TestIo.input("scene", "login");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/risk/captcha/image").param("scene", "login").param("target", "user-1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.captchaId").value(not(emptyString())));
    }

    @Test
    void verify_shouldReturnTrue() throws Exception {
        String body = "{\"captchaId\":\"captcha-1\",\"code\":\"1234\"}";

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/risk/captcha/verify").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$").value(true));
    }

    @Test
    void generate_missingScene_shouldReturn400() throws Exception {
        TestIo.input("scene", null);
        TestIo.output("status", 400);
        mockMvc.perform(get("/api/risk/captcha/image").param("target", "user-1")).andExpect(status().isBadRequest());
    }

}
