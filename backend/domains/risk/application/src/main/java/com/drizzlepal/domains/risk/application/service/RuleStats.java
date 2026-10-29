package com.drizzlepal.domains.risk.application.service;

/**
 * 规则统计结果。
 */
public record RuleStats(int totalRules, int enabledRules, int disabledRules) {}
