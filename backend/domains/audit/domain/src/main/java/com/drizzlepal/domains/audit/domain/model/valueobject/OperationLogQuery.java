package com.drizzlepal.domains.audit.domain.model.valueobject;

import java.time.LocalDateTime;

/**
 * 操作日志分页查询条件：全字段可空，为空即不过滤。
 */
public record OperationLogQuery(int page, int size, LocalDateTime timeFrom, LocalDateTime timeTo, String userId,
        String module, String action, String result, String traceId, String keyword) {}
