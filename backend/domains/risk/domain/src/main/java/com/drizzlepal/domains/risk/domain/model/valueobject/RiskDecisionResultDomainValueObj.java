package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.util.List;

import com.drizzlepal.domains.risk.domain.model.enums.RiskDecisionDomainEnum;
import com.drizzlepal.domains.risk.domain.model.enums.RiskLevelDomainEnum;

public record RiskDecisionResultDomainValueObj(RiskDecisionDomainEnum decision, RiskLevelDomainEnum level, int score, List<String> hitRuleCodes,
        String message) implements DomainValueObject {
}
