package com.drizzlepal.domains.common.application.service;

import com.drizzlepal.commons.security.PermissionAuditLogger;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DefaultPermissionAuditLoggerTest {

    @Mock
    DomainLogger domainLogger;

    @Test
    void logGrantedShouldNotCallDomainLogger() {
        PermissionAuditLogger logger = new DefaultPermissionAuditLogger(domainLogger);

        logger.logGranted("user1", "user:read", "权限校验通过");

        verifyNoInteractions(domainLogger);
    }

    @Test
    void logDeniedShouldCallDomainLogger() {
        PermissionAuditLogger logger = new DefaultPermissionAuditLogger(domainLogger);

        logger.logDenied("user1", "user:write", "无权访问");

        verify(domainLogger).auditEvent(eq(DomainLogger.EVENT_PERMISSION_DENIED), argThat(map ->
                "user1".equals(map.get(DomainLogger.FIELD_USER_ID))
                        && "user:write".equals(map.get(DomainLogger.FIELD_RESOURCE_ID))
                        && "denied".equals(map.get(DomainLogger.FIELD_RESULT))
                        && "无权访问".equals(map.get(DomainLogger.FIELD_REASON))));
    }

    @Test
    void logGrantedWithExtraShouldNotCallDomainLogger() {
        PermissionAuditLogger logger = new DefaultPermissionAuditLogger(domainLogger);

        logger.logGranted("user1", "user:read", "reason", Map.of("extra", "data"));

        verifyNoInteractions(domainLogger);
    }

    @Test
    void logDeniedWithExtraShouldDelegateToBaseMethod() {
        PermissionAuditLogger logger = new DefaultPermissionAuditLogger(domainLogger);

        logger.logDenied("user1", "user:write", "reason", Map.of("extra", "data"));

        verify(domainLogger).auditEvent(eq(DomainLogger.EVENT_PERMISSION_DENIED), argThat(map ->
                "user1".equals(map.get(DomainLogger.FIELD_USER_ID))
                        && "user:write".equals(map.get(DomainLogger.FIELD_RESOURCE_ID))
                        && "denied".equals(map.get(DomainLogger.FIELD_RESULT))
                        && "reason".equals(map.get(DomainLogger.FIELD_REASON))));
    }

}
