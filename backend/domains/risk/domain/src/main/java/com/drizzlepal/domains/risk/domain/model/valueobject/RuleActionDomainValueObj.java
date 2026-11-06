package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 规则动作：判定动作与拦截提示。
 */
@AllArgsConstructor
@Data
public class RuleActionDomainValueObj implements DomainValueObject {

    /** 判定动作（如 拦截、放行、审核） */
    String action;

    /** 拦截提示信息 */
    String message;

}
