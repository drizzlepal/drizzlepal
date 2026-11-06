package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

import com.drizzlepal.domains.risk.domain.model.enums.RiskDecisionDomainEnum;
import com.drizzlepal.domains.risk.domain.model.enums.RiskLevelDomainEnum;

/**
 * 风险判定结果：判定决策、风险等级、风险分、命中规则码与拒绝原因。
 */
@AllArgsConstructor
@Data
public class RiskDecisionResultDomainValueObj implements DomainValueObject {

    /** 判定决策（如 放行、拦截、审核） */
    RiskDecisionDomainEnum decision;

    /** 风险等级（如 低风险、中风险、高风险） */
    RiskLevelDomainEnum level;

    /** 风险评分 */
    int score;

    /** 命中规则码列表 */
    List<String> hitRuleCodes;

    /** 拒绝或提示信息 */
    String message;

}
