package com.drizzlepal.domains.risk.domain.service;

import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.domains.risk.domain.model.enums.RiskDecisionDomainEnum;
import com.drizzlepal.domains.risk.domain.model.enums.RiskLevelDomainEnum;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskDecisionResultDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RuleConditionDomainValueObj;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JavaType;

/**
 * 风险判定引擎实现：黑白名单优先 -> 规则逐条匹配 -> 计算综合分 -> 生成决策。
 */
public class RiskEngineImplDomainService implements RiskEngineDomainService {

    /** 拦截阈值分。 */
    private static final int SCORE_BLOCK_THRESHOLD = 80;
    /** 待核验阈值分。 */
    private static final int SCORE_CHALLENGE_THRESHOLD = 50;

    /** 风控规则列表。 */
    private final List<RiskRuleDomainValueObj> rules;
    /** 白名单列表。 */
    private final List<RiskWhitelistDomainValueObj> whitelists;
    /** 黑名单列表。 */
    private final List<RiskBlacklistDomainValueObj> blacklists;
    /** Jackson 对象映射器。 */
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 构造风险判定引擎：装配规则集与黑白名单数据。 */
    public RiskEngineImplDomainService(List<RiskRuleDomainValueObj> rules, List<RiskWhitelistDomainValueObj> whitelists,
            List<RiskBlacklistDomainValueObj> blacklists) {
        this.rules = rules;
        this.whitelists = whitelists;
        this.blacklists = blacklists;
    }

    @Override
    public RiskDecisionResultDomainValueObj judge(String scene, String userId, String identifier, String ip,
            String deviceId, String extraParams) {
        // 1. 白名单优先：命中直接放行
        if (matchWhitelist(typeOf(scene), userId, identifier, ip, deviceId)) {
            return new RiskDecisionResultDomainValueObj(RiskDecisionDomainEnum.PASS, RiskLevelDomainEnum.LOW, 0,
                    new ArrayList<>(), "命中白名单，直接放行");
        }

        // 2. 黑名单次优先：命中直接拒绝
        if (matchBlacklist(typeOf(scene), userId, identifier, ip, deviceId)) {
            return new RiskDecisionResultDomainValueObj(RiskDecisionDomainEnum.BLOCK, RiskLevelDomainEnum.CRITICAL, 100,
                    new ArrayList<>(), "命中黑名单，直接拒绝");
        }

        // 3. 规则逐条匹配（按优先级升序，已在外部排序）
        List<String> hitRuleCodes = new ArrayList<>();
        int maxScore = 0;
        String matchedMessage = null;
        for (RiskRuleDomainValueObj rule : rules) {
            if (!scene.equals(rule.getScene()) || !"ACTIVE".equals(rule.getStatus())) {
                continue;
            }
            if (matchConditions(rule.getConditionsJson(), userId, identifier, ip, deviceId, extraParams)) {
                hitRuleCodes.add(rule.getCode());
                int ruleScore = scoreOf(rule.getAction());
                if (ruleScore > maxScore) {
                    maxScore = ruleScore;
                    matchedMessage = rule.getMessage();
                }
            }
        }

        if (!hitRuleCodes.isEmpty()) {
            RiskDecisionDomainEnum decision = decisionOf(maxScore);
            RiskLevelDomainEnum level = levelOf(maxScore);
            return new RiskDecisionResultDomainValueObj(decision, level, maxScore, hitRuleCodes,
                    matchedMessage != null ? matchedMessage : "命中 " + hitRuleCodes.size() + " 条规则");
        }

        // 4. 未命中任何规则：默认放行
        return new RiskDecisionResultDomainValueObj(RiskDecisionDomainEnum.PASS, RiskLevelDomainEnum.LOW, 0,
                new ArrayList<>(), "未命中任何风控规则，默认放行");
    }

    @Override
    public RiskLevelDomainEnum levelOf(int score) {
        if (score >= SCORE_BLOCK_THRESHOLD) {
            return RiskLevelDomainEnum.CRITICAL;
        }
        if (score >= SCORE_CHALLENGE_THRESHOLD) {
            return RiskLevelDomainEnum.HIGH;
        }
        if (score > 0) {
            return RiskLevelDomainEnum.MEDIUM;
        }
        return RiskLevelDomainEnum.LOW;
    }

    private boolean matchWhitelist(String type, String userId, String identifier, String ip, String deviceId) {
        for (RiskWhitelistDomainValueObj wl : whitelists) {
            if (matchTarget(wl.getType(), type, userId, identifier, ip, deviceId, wl.getValue())) {
                return true;
            }
        }
        return false;
    }

    private boolean matchBlacklist(String type, String userId, String identifier, String ip, String deviceId) {
        for (RiskBlacklistDomainValueObj bl : blacklists) {
            if (matchTarget(bl.getType(), type, userId, identifier, ip, deviceId, bl.getValue())) {
                return true;
            }
        }
        return false;
    }

    private boolean matchTarget(String listType, String sceneType, String userId, String identifier, String ip,
            String deviceId, String listValue) {
        switch (listType) {
            case "USER" :
                return userId != null && userId.equals(listValue);
            case "IP" :
                return ip != null && ip.equals(listValue);
            case "DEVICE" :
                return deviceId != null && deviceId.equals(listValue);
            case "IDENTIFIER" :
                return identifier != null && identifier.equals(listValue);
            default :
                return false;
        }
    }

    private String typeOf(String scene) {
        switch (scene) {
            case "LOGIN" :
            case "REGISTER" :
                return "IDENTIFIER";
            case "TRANSFER" :
            case "WITHDRAW" :
                return "USER";
            default :
                return "IP";
        }
    }

    private boolean matchConditions(String conditionsJson, String userId, String identifier, String ip, String deviceId,
            String extraParams) {
        if (conditionsJson == null || conditionsJson.isBlank()) {
            return true;
        }
        try {
            JavaType conditionsType = objectMapper.getTypeFactory().constructParametricType(List.class,
                    RuleConditionDomainValueObj.class);
            List<RuleConditionDomainValueObj> conditions = objectMapper.readValue(conditionsJson, conditionsType);
            for (RuleConditionDomainValueObj condition : conditions) {
                if (!matchCondition(condition, userId, identifier, ip, deviceId, extraParams)) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean matchCondition(RuleConditionDomainValueObj condition, String userId, String identifier, String ip,
            String deviceId, String extraParams) {
        String fieldValue = resolveField(condition.getField(), userId, identifier, ip, deviceId, extraParams);
        if (fieldValue == null) {
            return "is_null".equals(condition.getOp());
        }
        if ("is_null".equals(condition.getOp()) || "is_not_null".equals(condition.getOp())) {
            return "is_not_null".equals(condition.getOp());
        }
        switch (condition.getOp()) {
            case "equals" :
                return condition.getValue().equals(fieldValue);
            case "not_equals" :
                return !condition.getValue().equals(fieldValue);
            case "contains" :
                return fieldValue.contains(condition.getValue());
            case "in" :
                for (String v : condition.getValue().split(",")) {
                    if (v.trim().equals(fieldValue)) {
                        return true;
                    }
                }
                return false;
            case "gt" :
                return compareNumber(fieldValue, condition.getValue()) > 0;
            case "lt" :
                return compareNumber(fieldValue, condition.getValue()) < 0;
            case "gte" :
                return compareNumber(fieldValue, condition.getValue()) >= 0;
            case "lte" :
                return compareNumber(fieldValue, condition.getValue()) <= 0;
            case "regex" :
                return fieldValue.matches(condition.getValue());
            default :
                return false;
        }
    }

    private String resolveField(String field, String userId, String identifier, String ip, String deviceId,
            String extraParams) {
        switch (field) {
            case "userId" :
                return userId;
            case "identifier" :
                return identifier;
            case "ip" :
                return ip;
            case "deviceId" :
                return deviceId;
            default :
                return null;
        }
    }

    private int compareNumber(String a, String b) {
        try {
            return Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
        } catch (NumberFormatException e) {
            return a.compareTo(b);
        }
    }

    private int scoreOf(String action) {
        switch (action) {
            case "DENY" :
                return 100;
            case "CHALLENGE" :
                return 60;
            case "ALLOW" :
                return 0;
            default :
                return 0;
        }
    }

    private RiskDecisionDomainEnum decisionOf(int score) {
        if (score >= SCORE_BLOCK_THRESHOLD) {
            return RiskDecisionDomainEnum.BLOCK;
        }
        if (score >= SCORE_CHALLENGE_THRESHOLD) {
            return RiskDecisionDomainEnum.CHALLENGE;
        }
        return RiskDecisionDomainEnum.PASS;
    }
}
