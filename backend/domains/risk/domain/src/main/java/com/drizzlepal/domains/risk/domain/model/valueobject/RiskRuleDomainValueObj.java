package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 风控规则：一次风控判定的判定逻辑与动作。
 *
 * <p>
 * 不可变规则，只追加不修改；启停状态通过 {@code status} 字段控制，优先级通过 {@code priority}
 * 字段控制（数字越小优先级越高）。
 * </p>
 */
public record RiskRuleDomainValueObj(String id, String code, String name, String scene, int priority, String conditionsJson,
        String action, String message, String status, LocalDateTime createdAt, LocalDateTime updatedAt,
        String createdBy, String updatedBy, boolean deleted) implements DomainValueObject {
}
