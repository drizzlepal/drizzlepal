package com.drizzlepal.domains.risk.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.risk.application.service.RiskAppService;
import com.drizzlepal.domains.risk.application.service.RiskAppServiceImpl;
import com.drizzlepal.domains.risk.application.service.RiskEventQueryAppService;
import com.drizzlepal.domains.risk.application.service.RiskEventQueryAppServiceImpl;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepositoryDomainRepository;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/**
 * 风控域应用装配：风控规则管理服务等。
 */
@Configuration
public class RiskApplicationConfig implements InfrastructureConfig {

    /**
     * 风控规则管理服务。
     *
     * @param ruleRepository 风控规则仓储
     * @return 规则管理服务
     */
    @Bean
    public RiskAppService riskAdminService(RiskRuleRepositoryDomainRepository ruleRepository) {
        return new RiskAppServiceImpl(ruleRepository);
    }

    /**
     * 风险事件查询服务。
     *
     * @param eventRepository 风险事件仓储
     * @return 事件查询服务
     */
    @Bean
    public RiskEventQueryAppService riskEventQueryService(RiskEventRepositoryDomainRepository eventRepository) {
        return new RiskEventQueryAppServiceImpl(eventRepository);
    }
}
