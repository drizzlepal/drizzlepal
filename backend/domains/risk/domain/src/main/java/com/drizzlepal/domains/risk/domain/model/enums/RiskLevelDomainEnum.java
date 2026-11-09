package com.drizzlepal.domains.risk.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/**
 * 风险等级：由综合风险分映射而来。
 */
public enum RiskLevelDomainEnum implements DomainEnum {
    /** 低风险。 */
    LOW("低风险"),
    /** 中风险。 */
    MEDIUM("中风险"),
    /** 高风险。 */
    HIGH("高风险"),
    /** 极高风险。 */
    CRITICAL("极高风险");

    /** 标签描述。 */
    private final String label;

    RiskLevelDomainEnum(String label) {
        this.label = label;
    }

    /** 获取标签描述。 */
    public String getLabel() {
        return label;
    }
}
