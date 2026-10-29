package com.drizzlepal.domains.risk.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.domains.risk.domain.model.enums.RiskDecision;
import com.drizzlepal.domains.risk.domain.model.enums.RiskLevel;

public record RiskDecisionResult(RiskDecision decision, RiskLevel level, int score, List<String> hitRuleCodes,
        String message) {}
