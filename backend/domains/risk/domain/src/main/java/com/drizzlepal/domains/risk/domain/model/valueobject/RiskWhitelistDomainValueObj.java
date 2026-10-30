package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 白名单：IP/用户/设备/设备指纹四类，命中即直接放行，优先于黑名单。
 */
public record RiskWhitelistDomainValueObj(String id, String type, String value, String reason, LocalDateTime expiredAt,
        LocalDateTime createdAt, String createdBy, boolean deleted) implements DomainValueObject {
}
