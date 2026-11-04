package com.drizzlepal.commons.logging;

import java.time.LocalDateTime;

public record RuntimeLog(LocalDateTime occurredAt, String level, String traceId, String service, String logger,
        String thread, String message, String exception, String deviceId) {

}
