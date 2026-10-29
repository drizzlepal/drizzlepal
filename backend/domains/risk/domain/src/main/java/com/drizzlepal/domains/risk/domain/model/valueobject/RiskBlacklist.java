package com.drizzlepal.domains.risk.domain.model.valueobject;

import java.time.LocalDateTime;

/**
 * 黑名单：IP/用户/设备/设备指纹四类，命中即直接拒绝，优先于白名单。
 */
public record RiskBlacklist(String id, String type, String value, String reason, LocalDateTime expiredAt,
        LocalDateTime createdAt, String createdBy, boolean deleted) {}
