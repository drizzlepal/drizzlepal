package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 规则动作：判定动作与拦截提示。
 */
public record RuleActionDomainValueObj(String action, String message) implements DomainValueObject { }
