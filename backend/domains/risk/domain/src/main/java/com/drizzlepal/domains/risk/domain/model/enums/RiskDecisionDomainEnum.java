package com.drizzlepal.domains.risk.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/**
 * 风控决策结果：PASS 放行、BLOCK 拒绝、CHALLENGE 待核验。
 */
public enum RiskDecisionDomainEnum implements DomainEnum {
    /** 放行。 */
    PASS("放行"),
    /** 拒绝。 */
    BLOCK("拒绝"),
    /** 待核验。 */
    CHALLENGE("待核验");

    /** 标签描述。 */
    private final String label;

    RiskDecisionDomainEnum(String label) {
        this.label = label;
    }

    /** 获取标签描述。 */
    public String getLabel() {
        return label;
    }
}
