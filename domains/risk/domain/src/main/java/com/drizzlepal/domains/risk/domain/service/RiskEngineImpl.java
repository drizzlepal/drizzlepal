package com.drizzlepal.domains.risk.domain.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.drizzlepal.domains.risk.domain.model.RiskBlacklist;
import com.drizzlepal.domains.risk.domain.model.RiskRule;
import com.drizzlepal.domains.risk.domain.model.RiskWhitelist;
import com.drizzlepal.domains.risk.domain.valueobject.RiskDecision;
import com.drizzlepal.domains.risk.domain.valueobject.RiskDecisionResult;
import com.drizzlepal.domains.risk.domain.valueobject.RiskLevel;
import com.drizzlepal.domains.risk.domain.valueobject.RuleCondition;
import com.drizzlepal.domains.risk.domain.valueobject.RuleAction;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;

/**
 * 风险判定引擎实现：黑白名单优先 -> 规则逐条匹配 -> 计算综合分 -> 生成决策。
 */
public class RiskEngineImpl implements RiskEngine {

    private static final int SCORE_BLOCK_THRESHOLD = 80;
    private static final int SCORE_CHALLENGE_THRESHOLD = 50;

    private final List<RiskRule> rules;
    private final List<RiskWhitelist> whitelists;
    private final List<RiskBlacklist> blacklists;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RiskEngineImpl(List<RiskRule> rules, List<RiskWhitelist> whitelists,
            List<RiskBlacklist> blacklists) {
        this.rules = rules;
        this.whitelists = whitelists;
        this.blacklists = blacklists;
    }

    @Override
    public RiskDecisionResult judge(String scene, String userId, String identifier, String ip,
            String deviceId, String extraParams) {
        // 1. 白名单优先：命中直接放行
        if (matchWhitelist(typeOf(scene), userId, identifier, ip, deviceId)) {
            return new RiskDecisionResult(RiskDecision.PASS, RiskLevel.LOW, 0,
                    new ArrayList<>(), "命中白名单，直接放行");
        }

        // 2. 黑名单次优先：命中直接拒绝
        if (matchBlacklist(typeOf(scene), userId, identifier, ip, deviceId)) {
            return new RiskDecisionResult(RiskDecision.BLOCK, RiskLevel.CRITICAL, 100,
                    new ArrayList<>(), "命中黑名单，直接拒绝");
        }

        // 3. 规则逐条匹配（按优先级升序，已在外部排序）
        List<String> hitRuleCodes = new ArrayList<>();
        int maxScore = 0;
        String matchedMessage = null;
        for (RiskRule rule : rules) {
            if (!scene.equals(rule.scene()) || !"ACTIVE".equals(rule.status())) {
                continue;
            }
            if (matchConditions(rule.conditionsJson(), userId, identifier, ip, deviceId,
                    extraParams)) {
                hitRuleCodes.add(rule.code());
                int ruleScore = scoreOf(rule.action());
                if (ruleScore > maxScore) {
                    maxScore = ruleScore;
                    matchedMessage = rule.message();
                }
            }
        }

        if (!hitRuleCodes.isEmpty()) {
            RiskDecision decision = decisionOf(maxScore);
            RiskLevel level = levelOf(maxScore);
            return new RiskDecisionResult(decision, level, maxScore, hitRuleCodes,
                    matchedMessage != null ? matchedMessage : "命中 " + hitRuleCodes.size() + " 条规则");
        }

        // 4. 未命中任何规则：默认放行
        return new RiskDecisionResult(RiskDecision.PASS, RiskLevel.LOW, 0, new ArrayList<>(),
                "未命中任何风控规则，默认放行");
    }

    @Override
    public RiskLevel levelOf(int score) {
        if (score >= SCORE_BLOCK_THRESHOLD) {
            return RiskLevel.CRITICAL;
        }
        if (score >= SCORE_CHALLENGE_THRESHOLD) {
            return RiskLevel.HIGH;
        }
        if (score > 0) {
            return RiskLevel.MEDIUM;
        }
        return RiskLevel.LOW;
    }

    private boolean matchWhitelist(String type, String userId, String identifier, String ip,
            String deviceId) {
        for (RiskWhitelist wl : whitelists) {
            if (matchTarget(wl.type(), type, userId, identifier, ip, deviceId, wl.value())) {
                return true;
            }
        }
        return false;
    }

    private boolean matchBlacklist(String type, String userId, String identifier, String ip,
            String deviceId) {
        for (RiskBlacklist bl : blacklists) {
            if (matchTarget(bl.type(), type, userId, identifier, ip, deviceId, bl.value())) {
                return true;
            }
        }
        return false;
    }

    private boolean matchTarget(String listType, String sceneType, String userId,
            String identifier, String ip, String deviceId, String listValue) {
        switch (listType) {
            case "USER":
                return userId != null && userId.equals(listValue);
            case "IP":
                return ip != null && ip.equals(listValue);
            case "DEVICE":
                return deviceId != null && deviceId.equals(listValue);
            case "IDENTIFIER":
                return identifier != null && identifier.equals(listValue);
            default:
                return false;
        }
    }

    private String typeOf(String scene) {
        switch (scene) {
            case "LOGIN":
            case "REGISTER":
                return "IDENTIFIER";
            case "TRANSFER":
            case "WITHDRAW":
                return "USER";
            default:
                return "IP";
        }
    }

    private boolean matchConditions(String conditionsJson, String userId, String identifier,
            String ip, String deviceId, String extraParams) {
        if (conditionsJson == null || conditionsJson.isBlank()) {
            return true;
        }
        try {
            List<RuleCondition> conditions = objectMapper.readValue(conditionsJson,
                    new TypeReference<List<RuleCondition>>() {});
            for (RuleCondition condition : conditions) {
                if (!matchCondition(condition, userId, identifier, ip, deviceId, extraParams)) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean matchCondition(RuleCondition condition, String userId, String identifier,
            String ip, String deviceId, String extraParams) {
        String fieldValue = resolveField(condition.field(), userId, identifier, ip, deviceId,
                extraParams);
        if (fieldValue == null) {
            return "is_null".equals(condition.op());
        }
        if ("is_null".equals(condition.op()) || "is_not_null".equals(condition.op())) {
            return "is_not_null".equals(condition.op());
        }
        switch (condition.op()) {
            case "equals":
                return condition.value().equals(fieldValue);
            case "not_equals":
                return !condition.value().equals(fieldValue);
            case "contains":
                return fieldValue.contains(condition.value());
            case "in":
                for (String v : condition.value().split(",")) {
                    if (v.trim().equals(fieldValue)) {
                        return true;
                    }
                }
                return false;
            case "gt":
                return compareNumber(fieldValue, condition.value()) > 0;
            case "lt":
                return compareNumber(fieldValue, condition.value()) < 0;
            case "gte":
                return compareNumber(fieldValue, condition.value()) >= 0;
            case "lte":
                return compareNumber(fieldValue, condition.value()) <= 0;
            case "regex":
                return fieldValue.matches(condition.value());
            default:
                return false;
        }
    }

    private String resolveField(String field, String userId, String identifier, String ip,
            String deviceId, String extraParams) {
        switch (field) {
            case "userId": return userId;
            case "identifier": return identifier;
            case "ip": return ip;
            case "deviceId": return deviceId;
            default: return null;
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
            case "DENY": return 100;
            case "CHALLENGE": return 60;
            case "ALLOW": return 0;
            default: return 0;
        }
    }

    private RiskDecision decisionOf(int score) {
        if (score >= SCORE_BLOCK_THRESHOLD) {
            return RiskDecision.BLOCK;
        }
        if (score >= SCORE_CHALLENGE_THRESHOLD) {
            return RiskDecision.CHALLENGE;
        }
        return RiskDecision.PASS;
    }
}
