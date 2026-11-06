package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 风控规则：一次风控判定的判定逻辑与动作。
 *
 * <p>
 * 不可变规则，只追加不修改；启停状态通过 {@code status} 字段控制，优先级通过 {@code priority}
 * 字段控制（数字越小优先级越高）。
 * </p>
 */
@AllArgsConstructor
@Data
public class RiskRuleDomainValueObj implements DomainValueObject {

    /** 规则 ID（主键） */
    String id;

    /** 规则编码 */
    String code;

    /** 规则名称 */
    String name;

    /** 适用业务场景 */
    String scene;

    /** 优先级，数字越小优先级越高 */
    int priority;

    /** 规则条件 JSON 串 */
    String conditionsJson;

    /** 触发动作类型（如 拦截、放行、审核） */
    String action;

    /** 提示信息 */
    String message;

    /** 规则状态（启用/禁用） */
    String status;

    /** 创建时间 */
    LocalDateTime createdAt;

    /** 更新时间 */
    LocalDateTime updatedAt;

    /** 创建人 */
    String createdBy;

    /** 更新人 */
    String updatedBy;

    /** 是否已软删除 */
    boolean deleted;

}
