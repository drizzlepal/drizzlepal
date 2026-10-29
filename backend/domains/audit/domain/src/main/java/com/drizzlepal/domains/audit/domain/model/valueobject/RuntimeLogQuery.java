package com.drizzlepal.domains.audit.domain.model.valueobject;

import java.time.LocalDateTime;

/**
 * 运行日志分页查询条件：全字段可空，为空即不过滤。
 */
public record RuntimeLogQuery(int page, int size, LocalDateTime timeFrom, LocalDateTime timeTo, String level,
        String service, String traceId, String loggerKeyword, String messageKeyword) {}
