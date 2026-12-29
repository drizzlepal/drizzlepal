package com.drizzlepal.domains.auth.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SessionInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        TestIo.input("sessionId", "sess-1");
        SessionInfraResult result = new SessionInfraResult("sess-1", "web", "device-1", "1.2.3.4", "Mozilla/5.0",
                true, "2026-08-12T10:00:00", "2026-08-12T10:30:00", "2026-08-13T10:00:00");
        TestIo.output("sessionId", result.getSessionId());

        assertEquals("sess-1", result.getSessionId());
        assertEquals("web", result.getDeviceType());
        assertEquals("device-1", result.getDeviceId());
        assertEquals("1.2.3.4", result.getClientIp());
        assertEquals("Mozilla/5.0", result.getUserAgent());
        assertEquals(true, result.isCurrent());
        assertEquals("2026-08-12T10:00:00", result.getIssuedAt());
        assertEquals("2026-08-12T10:30:00", result.getLastAccessAt());
        assertEquals("2026-08-13T10:00:00", result.getExpiresAt());
    }

}
