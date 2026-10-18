package com.drizzlepal.domains.risk.application.admin;

/**
 * 规则统计结果。
 */
public record RuleStats(int totalRules, int enabledRules, int disabledRules) {
}
