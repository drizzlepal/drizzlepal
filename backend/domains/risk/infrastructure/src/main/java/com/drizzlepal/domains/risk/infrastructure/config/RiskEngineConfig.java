package com.drizzlepal.domains.risk.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.risk.domain.model.RiskBlacklist;
import com.drizzlepal.domains.risk.domain.model.RiskRule;
import com.drizzlepal.domains.risk.domain.model.RiskWhitelist;
import com.drizzlepal.domains.risk.domain.repository.RiskBlacklistRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskWhitelistRepository;
import com.drizzlepal.domains.risk.domain.service.RiskEngine;
import com.drizzlepal.domains.risk.domain.service.RiskEngineImpl;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 风控域引擎装配：从仓储加载规则/黑白名单，构造 RiskEngine 单例。
 */
@Configuration
public class RiskEngineConfig extends AbstractInfrastructureConfig {

    /**
     * 构造风险判定引擎：从仓储加载全部启用规则与黑白名单。
     *
     * @param ruleRepository   风控规则仓储
     * @param whitelistRepository 白名单仓储
     * @param blacklistRepository 黑名单仓储
     * @return 风险判定引擎
     */
    @Bean
    public RiskEngine riskEngine(RiskRuleRepository ruleRepository,
            RiskWhitelistRepository whitelistRepository,
            RiskBlacklistRepository blacklistRepository) {
        List<RiskRule> rules = ruleRepository.page(
                new com.drizzlepal.domains.risk.domain.query.RiskRuleQuery(1, 10000, null, null,
                        null, "ACTIVE", null)).getRecords();
        List<RiskWhitelist> whitelists = whitelistRepository.page(
                new com.drizzlepal.domains.risk.domain.query.RiskWhitelistQuery(1, 10000, null,
                        null, null)).getRecords();
        List<RiskBlacklist> blacklists = blacklistRepository.page(
                new com.drizzlepal.domains.risk.domain.query.RiskBlacklistQuery(1, 10000, null,
                        null, null)).getRecords();
        return new RiskEngineImpl(rules, whitelists, blacklists);
    }
}
