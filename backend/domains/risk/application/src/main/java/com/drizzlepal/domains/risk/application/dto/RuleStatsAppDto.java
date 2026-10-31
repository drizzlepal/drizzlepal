package com.drizzlepal.domains.risk.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 规则统计结果。
 */
public record RuleStatsAppDto(int totalRules, int enabledRules, int disabledRules) implements ApplicationDto { }
