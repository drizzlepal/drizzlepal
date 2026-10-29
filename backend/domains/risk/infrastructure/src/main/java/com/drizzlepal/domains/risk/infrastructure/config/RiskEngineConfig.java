package com.drizzlepal.domains.risk.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklist;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRule;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelist;
import com.drizzlepal.domains.risk.domain.repository.RiskBlacklistRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskWhitelistRepository;
import com.drizzlepal.domains.risk.domain.service.RiskEngine;
import com.drizzlepal.domains.risk.domain.service.RiskEngineImpl;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import java.util.List;

/**
 * 风控域引擎装配：从仓储加载规则/黑白名单，构造 RiskEngine 单例。
 */
@Configuration
public class RiskEngineConfig implements InfrastructureConfig {

    /**
     * 构造风险判定引擎：从仓储加载全部启用规则与黑白名单。
     *
     * @param ruleRepository      风控规则仓储
     * @param whitelistRepository 白名单仓储
     * @param blacklistRepository 黑名单仓储
     * @return 风险判定引擎
     */
    @Bean
    public RiskEngine riskEngine(RiskRuleRepository ruleRepository, RiskWhitelistRepository whitelistRepository,
            RiskBlacklistRepository blacklistRepository) {
        List<RiskRule> rules = ruleRepository
                .page(new com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQuery(1, 10000, null, null, null,
                        "ACTIVE", null))
                .getRecords();
        List<RiskWhitelist> whitelists = whitelistRepository.page(
                new com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistQuery(1, 10000, null, null, null))
                .getRecords();
        List<RiskBlacklist> blacklists = blacklistRepository.page(
                new com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistQuery(1, 10000, null, null, null))
                .getRecords();
        return new RiskEngineImpl(rules, whitelists, blacklists);
    }
}
