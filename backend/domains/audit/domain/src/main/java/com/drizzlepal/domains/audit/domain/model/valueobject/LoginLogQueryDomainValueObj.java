package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 登录日志分页查询条件：全字段可空，为空即不过滤。
 */
public record LoginLogQueryDomainValueObj(int page, int size, LocalDateTime timeFrom, LocalDateTime timeTo,
        String eventType, String identifier, String terminal, String traceId,
        String keyword) implements DomainValueObject {}
