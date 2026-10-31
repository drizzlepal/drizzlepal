package com.drizzlepal.domains.risk.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskBlacklistRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskWhitelistRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.service.RiskEngineDomainService;
import com.drizzlepal.domains.risk.domain.service.RiskEngineImplDomainService;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import java.util.List;

/**
 * 风控域引擎装配：从仓储加载规则/黑白名单，构造 RiskEngineDomainService 单例。
 */
@Configuration
public class RiskEngineInfraConfig implements InfrastructureConfig {

    /**
     * 构造风险判定引擎：从仓储加载全部启用规则与黑白名单。
     *
     * @param ruleRepository
     *        风控规则仓储
     * @param whitelistRepository
     *        白名单仓储
     * @param blacklistRepository
     *        黑名单仓储
     * @return 风险判定引擎
     */
    @Bean
    public RiskEngineDomainService riskEngine(RiskRuleRepositoryDomainRepository ruleRepository,
            RiskWhitelistRepositoryDomainRepository whitelistRepository,
            RiskBlacklistRepositoryDomainRepository blacklistRepository) {
        List<RiskRuleDomainValueObj> rules = ruleRepository
                .page(new com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQueryDomainValueObj(1, 10000,
                        null, null, null, "ACTIVE", null))
                .getRecords();
        List<RiskWhitelistDomainValueObj> whitelists = whitelistRepository
                .page(new com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistQueryDomainValueObj(1,
                        10000, null, null, null))
                .getRecords();
        List<RiskBlacklistDomainValueObj> blacklists = blacklistRepository
                .page(new com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistQueryDomainValueObj(1,
                        10000, null, null, null))
                .getRecords();
        return new RiskEngineImplDomainService(rules, whitelists, blacklists);
    }
}
