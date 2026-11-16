package com.drizzlepal.domains.message.infrastructure.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.message.application.service.NotificationPrefAppService;
import com.drizzlepal.domains.message.infrastructure.config.NotificationPrefInfraConfig;
import com.drizzlepal.domains.message.infrastructure.controller.request.SendMessageInfraRequest;
import com.drizzlepal.domains.message.infrastructure.persistence.repository.NotificationPrefInfraRepository;

/**
 * {@link NotificationPrefInfraController} 单元测试：查询/更新偏好、空载荷校验、令牌缺失降级；
 * 附带 {@link NotificationPrefInfraConfig} 装配与 {@link SendMessageInfraRequest} 校验/转换测试。
 */
class NotificationPrefControllerTest {

    private static final String USER_ID = "user-1";

    private NotificationPrefAppService prefService;
    private TokenContextProvider tokenContextProvider;
    private NotificationPrefInfraController controller;

    @BeforeEach
    void setUp() {
        prefService = mock(NotificationPrefAppService.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of(USER_ID));
        controller = new NotificationPrefInfraController(prefService, tokenContextProvider);
    }

    @Test
    void getPrefs_shouldReturnServicePrefs() {
        when(prefService.getPrefs(USER_ID)).thenReturn(Map.of("system", true));

        TestIo.input("userId", USER_ID);
        ResponseEntity<Map<String, Boolean>> response = controller.getPrefs();

        TestIo.output("status", response.getStatusCode().value());
        assertEquals(200, response.getStatusCode().value());
        assertEquals(true, response.getBody().get("system"));
    }

    @Test
    void setPrefs_nonEmpty_shouldUpdateAndReturn() {
        when(prefService.getPrefs(USER_ID)).thenReturn(Map.of("system", true));
        Map<String, Boolean> prefs = new LinkedHashMap<>();
        prefs.put("system", true);
        prefs.put("notice", false);

        TestIo.input("prefs", prefs.toString());
        ResponseEntity<Map<String, Boolean>> response = controller.setPrefs(prefs);

        TestIo.output("updated", true);
        verify(prefService, times(1)).setPrefs(USER_ID, prefs);
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
    }

    @Test
    void setPrefs_empty_shouldThrow() {
        TestIo.input("prefs", "empty");
        assertThrows(AccessDeniedException.class, () -> controller.setPrefs(Map.of()));
        TestIo.output("thrown", true);
    }

    @Test
    void setPrefs_null_shouldThrow() {
        TestIo.input("prefs", "null");
        assertThrows(AccessDeniedException.class, () -> controller.setPrefs(null));
        TestIo.output("thrown", true);
    }

    @Test
    void setPrefs_missingToken_shouldThrow() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());

        TestIo.input("token", "missing");
        assertThrows(AccessDeniedException.class, () -> controller.setPrefs(Map.of("system", true)));
        TestIo.output("thrown", true);
    }

    @Test
    void config_shouldWireNotificationPrefService() {
        NotificationPrefInfraRepository prefRepository = mock(NotificationPrefInfraRepository.class);
        NotificationPrefInfraConfig config = new NotificationPrefInfraConfig();

        TestIo.input("config", "wire");
        var service = config.notificationPrefService(prefRepository);

        TestIo.output("service", service.getClass().getSimpleName());
        assertNotNull(service);
    }

    @Test
    void sendMessageRequest_toCommand_shouldMapFields() {
        SendMessageInfraRequest request = new SendMessageInfraRequest("user-2", "hello", "SYSTEM", "rel-1");

        TestIo.input("request", "valid");
        var command = request.toCommand();

        TestIo.output("receiverId", command.getReceiverId());
        assertEquals("user-2", command.getReceiverId());
        assertEquals("hello", command.getContent());
    }

    @Test
    void sendMessageRequest_validateBlankReceiver_shouldThrow() {
        SendMessageInfraRequest request = new SendMessageInfraRequest(" ", "hello", "SYSTEM", null);

        TestIo.input("receiverId", "blank");
        assertThrows(AccessDeniedException.class, request::validate);
        TestIo.output("thrown", true);
    }

    @Test
    void sendMessageRequest_validateBlankContent_shouldThrow() {
        SendMessageInfraRequest request = new SendMessageInfraRequest("user-2", " ", "SYSTEM", null);

        TestIo.input("content", "blank");
        assertThrows(AccessDeniedException.class, request::validate);
        TestIo.output("thrown", true);
    }

    @Test
    void sendMessageRequest_validateTooLong_shouldThrow() {
        SendMessageInfraRequest request = new SendMessageInfraRequest("user-2", "x".repeat(1025), "SYSTEM", null);

        TestIo.input("content", "too-long");
        assertThrows(AccessDeniedException.class, request::validate);
        TestIo.output("thrown", true);
    }

    @Test
    void sendMessageRequest_defaultConstructorAndAccessors_shouldRoundTrip() {
        SendMessageInfraRequest request = new SendMessageInfraRequest();
        request.setReceiverId("user-2");
        request.setContent("hello");
        request.setType("SYSTEM");
        request.setRelatedId("rel-1");

        TestIo.input("receiverId", request.getReceiverId());
        assertEquals("user-2", request.getReceiverId());
        assertEquals("hello", request.getContent());
        assertEquals("SYSTEM", request.getType());
        assertEquals("rel-1", request.getRelatedId());
    }
}