package com.drizzlepal.domains.risk.domain.model.enums;

/**
 * 风控决策结果：PASS 放行、BLOCK 拒绝、CHALLENGE 待核验。
 */
public enum RiskDecision {
    /** 放行。 */
    PASS("放行"),
    /** 拒绝。 */
    BLOCK("拒绝"),
    /** 待核验。 */
    CHALLENGE("待核验");

    private final String label;

    RiskDecision(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
