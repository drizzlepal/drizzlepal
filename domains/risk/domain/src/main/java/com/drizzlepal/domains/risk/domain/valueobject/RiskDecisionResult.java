package com.drizzlepal.domains.risk.domain.valueobject;

import java.util.List;

public record RiskDecisionResult(RiskDecision decision, RiskLevel level, int score,
        List<String> hitRuleCodes, String message) {
}
