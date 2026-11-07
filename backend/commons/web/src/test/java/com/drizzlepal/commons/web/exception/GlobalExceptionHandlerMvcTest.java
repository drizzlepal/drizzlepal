package com.drizzlepal.commons.web.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.exception.DomainException;
import com.drizzlepal.domains.common.domain.exception.ErrorResponse;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 验证 GlobalExceptionHandler 在 Spring MVC 链路上将异常统一序列化为 ErrorResponse。 */
@SpringBootTest(classes = GlobalExceptionHandlerMvcTest.TestWebApplication.class)
@AutoConfigureMockMvc
class GlobalExceptionHandlerMvcTest {

    @SpringBootApplication
    @Import(StubController.class)
    static class TestWebApplication {

        /**
         * ErrorResponse 仅暴露 code()/type() 等非 getter 风格访问器， 默认 Jackson
         * 发现不到属性导致全局异常处理器响应体序列化失败（No acceptable representation），
         * 这里仅在本测试上下文按字段可见性开启序列化。
         */
        @Bean
        Jackson2ObjectMapperBuilderCustomizer errorResponseFieldVisibility() {
            return builder -> builder.visibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        }

    }

    @RestController
    @RequestMapping("/stub")
    static class StubController {

        @GetMapping("/domain-error")
        public void domainError() {
            throw new StubDomainException("业务校验失败");
        }

        @GetMapping("/unknown-error")
        public void unknownError() {
            throw new IllegalStateException("db exploded");
        }

        @GetMapping("/wrapped-access-denied")
        public void wrappedAccessDenied() {
            throw new RuntimeException(new IllegalStateException(new AccessDeniedException("当前用户不存在或访问令牌无效")));
        }

        @GetMapping("/unknown-error-type")
        public void unknownErrorType() {
            throw new AssertionError("secret error detail");
        }

    }

    private static final class StubDomainException extends DomainException {

        private StubDomainException(String message) {
            super(message);
        }

    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void serializesDomainExceptionAsUnifiedErrorResponse() throws Exception {
        TestIo.input("path", "/stub/domain-error");
        TestIo.output("expect", "400 DOMAIN StubDomain");
        mockMvc.perform(get("/stub/domain-error").accept(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest())
                .andExpect(header().string(TraceId.HTTP_HEADER, not(emptyString())))
                .andExpect(jsonPath("$.code").value("StubDomain")).andExpect(jsonPath("$.type").value("DOMAIN"))
                .andExpect(jsonPath("$.message").value("业务校验失败"));
    }

    @Test
    void serializesUnknownExceptionAsUnifiedInternalError() throws Exception {
        TestIo.input("path", "/stub/unknown-error");
        TestIo.output("expect", "500 SYSTEM INTERNAL_ERROR");
        mockMvc.perform(get("/stub/unknown-error").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError()).andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.type").value("SYSTEM")).andExpect(jsonPath("$.message").value("服务器内部错误"));
    }

    @Test
    void serializesWrappedAccessDeniedAsForbidden() throws Exception {
        TestIo.input("path", "/stub/wrapped-access-denied");
        TestIo.output("expect", "403 AUTHORIZATION AccessDenied");
        mockMvc.perform(get("/stub/wrapped-access-denied").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("AccessDenied"))
                .andExpect(jsonPath("$.type").value("AUTHORIZATION"))
                .andExpect(jsonPath("$.message").value("当前用户不存在或访问令牌无效"));
    }

    @Test
    void serializesUnknownErrorTypeAsUnifiedInternalError() throws Exception {
        TestIo.input("path", "/stub/unknown-error-type");
        TestIo.output("expect", "500 SYSTEM INTERNAL_ERROR");
        mockMvc.perform(get("/stub/unknown-error-type").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError()).andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.type").value("SYSTEM")).andExpect(jsonPath("$.message").value("服务器内部错误"));
    }

    @Test
    void echoesTraceIdFromRequestHeaderIntoResponse() throws Exception {
        TestIo.input("path", "/stub/domain-error");
        TestIo.output("traceId", "fixed-trace-123");
        mockMvc.perform(get("/stub/domain-error").header(TraceId.HTTP_HEADER, "fixed-trace-123")
                .accept(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest())
                .andExpect(header().string(TraceId.HTTP_HEADER, "fixed-trace-123"))
                .andExpect(jsonPath("$.code").value("StubDomain"))
                .andExpect(jsonPath("$.traceId").value("fixed-trace-123"));
    }

}
