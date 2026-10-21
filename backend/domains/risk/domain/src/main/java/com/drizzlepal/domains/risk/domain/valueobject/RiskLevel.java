package com.drizzlepal.domains.risk.domain.valueobject;

/**
 * 风险等级：由综合风险分映射而来。
 */
public enum RiskLevel {
    /** 低风险。 */
    LOW("低风险"),
    /** 中风险。 */
    MEDIUM("中风险"),
    /** 高风险。 */
    HIGH("高风险"),
    /** 极高风险。 */
    CRITICAL("极高风险");

    private final String label;

    RiskLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
