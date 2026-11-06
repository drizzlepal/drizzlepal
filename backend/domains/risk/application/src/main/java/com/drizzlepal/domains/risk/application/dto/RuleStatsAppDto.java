package com.drizzlepal.domains.risk.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 规则统计结果。
 */
@AllArgsConstructor
@Data
public class RuleStatsAppDto implements ApplicationDto {

    /**
     * 规则总数
     */
    int totalRules;

    /**
     * 启用的规则数
     */
    int enabledRules;

    /**
     * 禁用的规则数
     */
    int disabledRules;

}
